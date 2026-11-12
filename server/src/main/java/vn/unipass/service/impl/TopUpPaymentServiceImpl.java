package vn.unipass.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.config.ZaloPayProperties;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.payment.ZaloPayCallbackRequest;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.payment.ZaloPayCallbackResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
import vn.unipass.dto.response.wallet.TopUpReturnResponse;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TransitAccount;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.TopUpPaymentMapper;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.IdempotencyService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TopUpPaymentService;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.ZaloPayGatewayClient;
import vn.unipass.service.ZaloPayGatewayClient.CreatedOrder;
import vn.unipass.service.ZaloPayGatewayClient.QueryResult;
import vn.unipass.service.WalletPinService;
import vn.unipass.service.calculator.ZaloPayEndpoints;
import vn.unipass.service.calculator.ZaloPaySigner;
import vn.unipass.util.MoneyUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class TopUpPaymentServiceImpl implements TopUpPaymentService {

    static final String PROVIDER = "ZALOPAY";
    static final String APP_USER = "unipass";
    static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    static final DateTimeFormatter APP_TRANS_DAY = DateTimeFormatter.ofPattern("yyMMdd");
    static final ObjectMapper JSON = new ObjectMapper();
    /** The public return check asks ZaloPay at most once per order in this window (UNI-80 G7). */
    static final Duration RETURN_QUERY_COOLDOWN = Duration.ofSeconds(2);

    /** What ZaloPay said about one payment, reduced to what the wallet needs to decide. */
    enum Outcome { SUCCESS, FAILED, UNKNOWN }

    TransitAccountRepository transitAccountRepository;
    PaymentRepository paymentRepository;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    IdempotencyService idempotencyService;
    WalletPinService walletPinService;
    LedgerService ledgerService;
    SystemLogService systemLogService;
    TopUpPaymentMapper topUpPaymentMapper;
    ZaloPayProperties properties;
    ZaloPayGatewayClient gatewayClient;
    TransactionTemplate transactionTemplate;
    Clock clock;
    NotificationPublisher notificationPublisher;
    // One process only: a second API instance would keep its own windows. Entries older than a minute are dropped.
    Map<String, Instant> lastReturnQuery = new ConcurrentHashMap<>();

    // One request to top up through ZaloPay. Same checks as the direct top-up, then a PENDING payment and order_url.
    @Override
    @Transactional
    public IdempotentResult<TopUpRequestResponse> createTopUp(UUID transitAccountId, CreateTopUpRequest request,
            String idempotencyKey, String clientIp) {
        log.info("[TopUpPaymentService.createTopUp] Top-up request for account: {}, amount: {} VND", transitAccountId,
                request.getAmountVnd());
        requireGatewayEnabled();
        UUID userId = currentUserService.currentUserId();
        long amount = MoneyUtils.requireValidVnd(request.getAmountVnd());
        if (amount % 1_000 != 0) {
            log.warn("[TopUpPaymentService.createTopUp] Amount {} is not a multiple of 1,000 VND", amount);
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
        }
        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.WALLET_TOPUP, userId, idempotencyKey,
                "GATEWAY|" + transitAccountId + "|" + amount, HttpStatus.OK.value());
        return idempotencyService.execute(idempotency, TopUpRequestResponse.class,
                () -> doCreate(userId, transitAccountId, amount, request.getPin()));
    }

    private TopUpRequestResponse doCreate(UUID userId, UUID transitAccountId, long amount, String pin) {
        TransitAccount account = requireOwnedAccount(userId, transitAccountId, "createTopUp");
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[TopUpPaymentService.createTopUp] Account {} is {}, request refused", transitAccountId, account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
        walletPinService.verifyPin(transitAccountId, pin);

        UUID paymentId = UUID.randomUUID();
        Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                .paymentId(paymentId)
                .transitAccountId(transitAccountId)
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.PENDING)
                .amountVnd(amount)
                .providerCode(PROVIDER)
                .providerTxnId("pending-" + paymentId)
                .createdBy(userId)
                .updatedBy(userId)
                .build());

        OffsetDateTime createdAt = payment.getCreatedAt();
        String appTransId = APP_TRANS_DAY.format(createdAt.atZoneSameInstant(VIETNAM)) + "_"
                + paymentId.toString().replace("-", "");
        String appTime = Long.toString(createdAt.toInstant().toEpochMilli());
        String amountText = Long.toString(amount);
        String embedData = "{\"redirecturl\":\"" + properties.redirectUrl() + "?app_trans_id=" + appTransId + "\"}";
        String item = "[]";
        String mac = ZaloPaySigner.createMac(properties.key1(), properties.appId(), appTransId, APP_USER, amountText,
                appTime, embedData, item);

        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("app_id", Long.parseLong(properties.appId()));
        fields.put("app_user", APP_USER);
        fields.put("app_trans_id", appTransId);
        fields.put("app_time", createdAt.toInstant().toEpochMilli());
        fields.put("amount", amount);
        fields.put("item", item);
        fields.put("embed_data", embedData);
        fields.put("description", "UniPass nap vi " + appTransId);
        // Website flow. bank_code is not part of the MAC. Source: overview, "bank_code phải là zalopayapp".
        fields.put("bank_code", "zalopayapp");
        fields.put("mac", mac);
        // Not part of the MAC. One minute past our window (overview: 300 to 2,592,000 seconds).
        fields.put("expire_duration_seconds", ZaloPayEndpoints.orderLifetimeSeconds(properties.expireMinutes()));
        if (properties.callbackUrl() != null && !properties.callbackUrl().isBlank()) {
            fields.put("callback_url", properties.callbackUrl());
        }

        CreatedOrder order = gatewayClient.createOrder(fields);
        if (!order.accepted()) {
            log.warn("[TopUpPaymentService.createTopUp] ZaloPay rejected order {}", appTransId);
            throw new AppException(ErrorCode.PAYMENT_ORDER_REJECTED);
        }
        payment.setProviderTxnId(appTransId);
        paymentRepository.save(payment);

        TopUpRequestResponse response = present(payment);
        response.setPaymentUrl(order.orderUrl());
        response.setZpTransToken(order.zpTransToken());
        response.setAppId(order.appId());
        response.setAppTransId(appTransId);
        systemLogService.log("TopUpPaymentService", "createTopUp", "INFO",
                "Top-up request " + paymentId + " for account " + transitAccountId + ", " + amount + " VND, PENDING");
        return response;
    }

    // The owner's view of one request. Another wallet's payment id is a 404 so its existence is not shown.
    @Override
    public TopUpRequestResponse getStatus(UUID transitAccountId, UUID paymentId, String clientIp) {
        log.info("[TopUpPaymentService.getStatus] account: {}, payment: {}", transitAccountId, paymentId);
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "getStatus");
        Payment payment = paymentRepository.findById(paymentId)
                .filter(p -> transitAccountId.equals(p.getTransitAccountId()) && isGatewayTopUp(p))
                .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
        return present(refreshFromGateway(payment));
    }

    // The redirect only names the order. The result comes from the query API, at most once per order every 2 seconds.
    @Override
    public TopUpReturnResponse confirmFromReturn(String appTransId, String clientIp) {
        log.info("[TopUpPaymentService.confirmFromReturn] Browser returned for app_trans_id: {}", appTransId);
        requireGatewayEnabled();
        Payment payment = paymentRepository.findByProviderCodeAndProviderTxnId(PROVIDER, appTransId)
                .filter(this::isGatewayTopUp)
                .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
        Payment current = queryWindowOpen(appTransId) ? refreshFromGateway(payment) : payment;
        TopUpReturnResponse response = topUpPaymentMapper.toReturnResponse(current);
        response.setExpiresAt(current.getCreatedAt().plusMinutes(properties.expireMinutes()));
        response.setSandbox(properties.sandbox());
        return response;
    }

    // True when ZaloPay may be asked about this order now; records the time so a flood of calls gets the stored state.
    private boolean queryWindowOpen(String appTransId) {
        Instant now = clock.instant();
        lastReturnQuery.values().removeIf(at -> at.isBefore(now.minus(Duration.ofMinutes(1))));
        boolean[] open = {false};
        lastReturnQuery.compute(appTransId, (key, last) -> {
            if (last == null || !last.plus(RETURN_QUERY_COOLDOWN).isAfter(now)) {
                open[0] = true;
                return now;
            }
            return last;
        });
        return open[0];
    }

    // Callback is sent only after ZaloPay has collected the money. return_code 2 means we already credited it.
    // A request already marked FAILED (expired, or an earlier query said unpaid) is still credited once when this
    // callback is valid: ZaloPay will not call again after return_code 2.
    @Override
    public ZaloPayCallbackResponse confirmFromCallback(ZaloPayCallbackRequest callback) {
        log.info("[TopUpPaymentService.confirmFromCallback] Callback received");
        if (!properties.configured()) {
            return new ZaloPayCallbackResponse(-1, "Gateway is disabled");
        }
        if (callback == null || !ZaloPaySigner.callbackValid(properties.key2(), callback.data(), callback.mac())) {
            log.warn("[TopUpPaymentService.confirmFromCallback] Signature check failed");
            systemLogService.log("TopUpPaymentService", "confirmFromCallback", "WARN", "Callback signature invalid");
            return new ZaloPayCallbackResponse(-1, "Invalid signature");
        }
        JsonNode data;
        try {
            data = JSON.readTree(callback.data());
        } catch (Exception ex) {
            return new ZaloPayCallbackResponse(-1, "Invalid data");
        }
        if (!appIdMatches(data)) {
            log.warn("[TopUpPaymentService.confirmFromCallback] app_id does not match this merchant");
            systemLogService.log("TopUpPaymentService", "confirmFromCallback", "WARN", "Callback app_id mismatch");
            return new ZaloPayCallbackResponse(-1, "Invalid app_id");
        }
        String appTransId = data.path("app_trans_id").asText("");
        long amount = data.path("amount").asLong(-1L);
        Payment payment = paymentRepository.findByProviderCodeAndProviderTxnId(PROVIDER, appTransId)
                .filter(this::isGatewayTopUp).orElse(null);
        if (payment == null) {
            return new ZaloPayCallbackResponse(-1, "Order not found");
        }
        int code = acceptCollectedPayment(payment.getPaymentId(), amount);
        if (code == -1) {
            log.warn("[TopUpPaymentService.confirmFromCallback] Amount mismatch for payment {}: gateway {}, order {}",
                    payment.getPaymentId(), amount, payment.getAmountVnd());
            systemLogService.log("TopUpPaymentService", "confirmFromCallback", "WARN",
                    "Callback amount mismatch for payment " + payment.getPaymentId());
            return new ZaloPayCallbackResponse(-1, "Invalid amount");
        }
        return code == 1
                ? new ZaloPayCallbackResponse(1, "success")
                : new ZaloPayCallbackResponse(2, "Order already confirmed");
    }

    private boolean appIdMatches(JsonNode data) {
        try {
            return data.path("app_id").asLong(-1L) == Long.parseLong(properties.appId());
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    // Asks ZaloPay about a PENDING payment, and about a FAILED one in case the money arrived after we closed it.
    // return_code 1 paid, 2 failed, 3 still open. A FAILED row is left closed unless the query says it was paid.
    private Payment refreshFromGateway(Payment payment) {
        if (payment.getStatus() != PaymentStatus.PENDING && payment.getStatus() != PaymentStatus.FAILED) {
            return payment;
        }
        QueryResult result = properties.configured()
                ? gatewayClient.queryOrder(payment.getProviderTxnId())
                : QueryResult.unavailable();
        Outcome outcome = switch (result.returnCode()) {
            case 1 -> Outcome.SUCCESS;
            case 2 -> Outcome.FAILED;
            default -> Outcome.UNKNOWN;
        };
        if (payment.getStatus() == PaymentStatus.FAILED && outcome != Outcome.SUCCESS) {
            return payment;
        }
        return applyOutcome(payment.getPaymentId(), outcome, result.amountVnd());
    }

    // return_code 1 credited now, 2 already credited, -1 amount does not match and nothing changed.
    private int acceptCollectedPayment(UUID paymentId, long gatewayAmount) {
        Integer code = transactionTemplate.execute(status -> {
            Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                    .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
            return creditIfCollected(payment, gatewayAmount);
        });
        return code == null ? -1 : code;
    }

    // The only place a payment leaves PENDING for a non-payment. A row lock stops two callers crediting twice.
    private Payment applyOutcome(UUID paymentId, Outcome outcome, long gatewayAmount) {
        return transactionTemplate.execute(status -> {
            Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                    .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
            if (outcome == Outcome.SUCCESS) {
                creditIfCollected(payment, gatewayAmount);
                return payment;
            }
            if (payment.getStatus() != PaymentStatus.PENDING) {
                return payment;
            }
            if (outcome == Outcome.FAILED || (outcome == Outcome.UNKNOWN && isExpired(payment))) {
                finish(payment, PaymentStatus.FAILED);
                notifyTopUpFailed(payment, outcome == Outcome.FAILED);
            }
            return payment;
        });
    }

    // 1 credited, 2 already credited, -1 amount mismatch and the row is unchanged.
    private int creditIfCollected(Payment payment, long gatewayAmount) {
        if (payment.getStatus() == PaymentStatus.SUCCEEDED) {
            return 2;
        }
        if (payment.getStatus() != PaymentStatus.PENDING && payment.getStatus() != PaymentStatus.FAILED) {
            return 2;
        }
        if (gatewayAmount != payment.getAmountVnd()) {
            log.warn("[TopUpPaymentService.applyOutcome] Amount mismatch for payment {}, not credited", payment.getPaymentId());
            systemLogService.log("TopUpPaymentService", "applyOutcome", "WARN",
                    "Gateway amount differs from the order, payment " + payment.getPaymentId() + " not credited");
            return -1;
        }
        if (payment.getStatus() == PaymentStatus.FAILED) {
            log.warn("[TopUpPaymentService.credit] Payment {} was FAILED; the gateway confirmed collection, crediting once",
                    payment.getPaymentId());
            systemLogService.log("TopUpPaymentService", "credit", "WARN",
                    "Crediting a FAILED top-up after the gateway confirmed collection, payment " + payment.getPaymentId());
        }
        credit(payment);
        return 1;
    }

    // The gateway confirmed the money: one TOPUP ledger line and the payment SUCCEEDED, in the caller's transaction.
    private void credit(Payment payment) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        LedgerEntryRecord entry = ledgerService.post(payment.getTransitAccountId(), LedgerEntryType.TOPUP,
                LedgerDirection.CR, payment.getAmountVnd(), LedgerSource.ofPayment(payment.getPaymentId()));
        payment.setStatus(PaymentStatus.SUCCEEDED);
        payment.setPaidAt(now);
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());
        payment.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
        paymentRepository.save(payment);
        log.info("[TopUpPaymentService.credit] Payment {} succeeded, +{} VND, balance after: {} VND", payment.getPaymentId(),
                payment.getAmountVnd(), entry.balanceAfterVnd());
        systemLogService.log("TopUpPaymentService", "credit", "INFO", "Gateway top-up +" + payment.getAmountVnd()
                + " VND for account " + payment.getTransitAccountId() + ", payment " + payment.getPaymentId()
                + ", ledgerEntryId=" + entry.ledgerEntryId());
        // Tells the wallet owner in the app only; the amount is the gateway-confirmed payment amount (UNI-81 Q5, Q17).
        transitAccountRepository.findById(payment.getTransitAccountId()).map(TransitAccount::getPassengerId).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.WALLET_TOPUP, passengerId,
                        Map.of("method", "ZaloPay", "paidAt", NotificationFormats.dateTime(now)),
                        Map.of("amount", payment.getAmountVnd(), "balance", entry.balanceAfterVnd()),
                        Map.of("transitAccountId", payment.getTransitAccountId().toString()))));
    }

    // Tells the wallet owner the request ended without money: the gateway refused it, or it stayed unpaid until it expired.
    // A later gateway confirmation still credits the wallet once (UNI-79), which the text says. Source: UNI-81, request of 2026-11-11.
    private void notifyTopUpFailed(Payment payment, boolean gatewayRefused) {
        String reason = gatewayRefused
                ? "ZaloPay báo giao dịch không thành công"
                : "đơn nạp đã hết hạn sau " + properties.expireMinutes() + " phút mà chưa được thanh toán";
        transitAccountRepository.findById(payment.getTransitAccountId()).map(TransitAccount::getPassengerId).ifPresent(passengerId ->
                notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.WALLET_TOPUP_FAILED, passengerId,
                        Map.of("requestedAt", NotificationFormats.dateTime(payment.getCreatedAt()), "reason", reason),
                        Map.of("amount", payment.getAmountVnd()), Map.of("paymentId", payment.getPaymentId().toString()))));
    }

    private void finish(Payment payment, PaymentStatus status) {
        payment.setStatus(status);
        payment.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
        paymentRepository.save(payment);
        log.info("[TopUpPaymentService.finish] Payment {} is now {}", payment.getPaymentId(), status);
        systemLogService.log("TopUpPaymentService", "finish", "INFO",
                "Top-up payment " + payment.getPaymentId() + " ended as " + status + ", wallet not credited");
    }

    private boolean isExpired(Payment payment) {
        return payment.getCreatedAt().plusMinutes(properties.expireMinutes()).isBefore(OffsetDateTime.now(clock));
    }

    private boolean isGatewayTopUp(Payment payment) {
        return payment.getPurpose() == PaymentPurpose.WALLET_TOPUP && PROVIDER.equals(payment.getProviderCode());
    }

    private TopUpRequestResponse present(Payment payment) {
        TopUpRequestResponse response = topUpPaymentMapper.toResponse(payment);
        response.setExpiresAt(payment.getCreatedAt().plusMinutes(properties.expireMinutes()));
        response.setSandbox(properties.sandbox());
        return response;
    }

    private void requireGatewayEnabled() {
        if (!properties.configured()) {
            log.warn("[TopUpPaymentService] The payment gateway is disabled");
            throw new AppException(ErrorCode.PAYMENT_GATEWAY_DISABLED);
        }
    }

    // 404 when the account does not exist, then 403 when the caller is not its owner (same rule as WalletService).
    private TransitAccount requireOwnedAccount(UUID userId, UUID transitAccountId, String method) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId)
                .orElseThrow(() -> {
                    log.warn("[TopUpPaymentService.{}] No transit account {}", method, transitAccountId);
                    return new AppException(ErrorCode.WALLET_NOT_FOUND);
                });
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[TopUpPaymentService.{}] User {} does not own account {}", method, userId, transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        return account;
    }
}
