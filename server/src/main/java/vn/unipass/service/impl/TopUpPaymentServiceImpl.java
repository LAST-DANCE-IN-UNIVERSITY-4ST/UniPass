package vn.unipass.service.impl;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.Clock;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import vn.unipass.config.VnPayProperties;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.wallet.CreateTopUpRequest;
import vn.unipass.dto.response.payment.VnPayIpnResponse;
import vn.unipass.dto.response.wallet.TopUpRequestResponse;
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
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.IdempotencyService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.TopUpPaymentService;
import vn.unipass.service.VnPayGatewayClient;
import vn.unipass.service.VnPayGatewayClient.QueryResult;
import vn.unipass.service.WalletPinService;
import vn.unipass.service.calculator.VnPaySigner;
import vn.unipass.util.MoneyUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class TopUpPaymentServiceImpl implements TopUpPaymentService {

    static final String PROVIDER = "VNPAY";
    static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    static final DateTimeFormatter VNP_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** What the gateway said about one payment, reduced to what the wallet needs to decide. */
    enum Outcome { SUCCESS, CANCELLED, FAILED, UNKNOWN }

    TransitAccountRepository transitAccountRepository;
    PaymentRepository paymentRepository;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    IdempotencyService idempotencyService;
    WalletPinService walletPinService;
    LedgerService ledgerService;
    SystemLogService systemLogService;
    TopUpPaymentMapper topUpPaymentMapper;
    VnPayProperties properties;
    VnPayGatewayClient gatewayClient;
    TransactionTemplate transactionTemplate;
    Clock clock;

    // One request to top up through the gateway. Same checks as the direct top-up (owner, ACTIVE wallet, PIN, amount),
    // then a PENDING payment and the signed URL. A wrong PIN rolls the key back so a retry runs again (UNI-75 Q9).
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
                () -> doCreate(userId, transitAccountId, amount, request.getPin(), clientIp));
    }

    private TopUpRequestResponse doCreate(UUID userId, UUID transitAccountId, long amount, String pin, String clientIp) {
        TransitAccount account = requireOwnedAccount(userId, transitAccountId, "createTopUp");
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[TopUpPaymentService.createTopUp] Account {} is {}, request refused", transitAccountId, account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
        walletPinService.verifyPin(transitAccountId, pin);

        UUID paymentId = UUID.randomUUID();
        String txnRef = paymentId.toString().replace("-", "");
        Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                .paymentId(paymentId)
                .transitAccountId(transitAccountId)
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.PENDING)
                .amountVnd(amount)
                .providerCode(PROVIDER)
                .providerTxnId(txnRef)
                .createdBy(userId)
                .updatedBy(userId)
                .build());

        OffsetDateTime createdAt = payment.getCreatedAt();
        OffsetDateTime expiresAt = createdAt.plusMinutes(properties.expireMinutes());
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", properties.tmnCode());
        params.put("vnp_Amount", Long.toString(VnPaySigner.toVnpAmount(amount)));
        params.put("vnp_CreateDate", VNP_DATE.format(createdAt.atZoneSameInstant(VIETNAM)));
        params.put("vnp_ExpireDate", VNP_DATE.format(expiresAt.atZoneSameInstant(VIETNAM)));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_IpAddr", clientIp == null || clientIp.isBlank() ? "127.0.0.1" : clientIp);
        params.put("vnp_Locale", "vn");
        params.put("vnp_OrderInfo", "Nap vi UniPass " + txnRef.substring(0, 8));
        params.put("vnp_OrderType", "other");
        params.put("vnp_ReturnUrl", properties.returnUrl());
        params.put("vnp_TxnRef", txnRef);

        TopUpRequestResponse response = present(payment);
        response.setPaymentUrl(properties.payUrl() + "?" + VnPaySigner.signedQuery(params, properties.hashSecret()));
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
        return present(refreshFromGateway(payment, clientIp));
    }

    // Return URL: the signature proves the parameters came from VNPay, but the result is taken from QueryDr (Q23, D1).
    @Override
    public TopUpRequestResponse confirmFromReturn(Map<String, String> params, String clientIp) {
        log.info("[TopUpPaymentService.confirmFromReturn] Browser returned from the gateway");
        requireGatewayEnabled();
        if (!VnPaySigner.verify(params, properties.hashSecret())) {
            log.warn("[TopUpPaymentService.confirmFromReturn] Signature check failed");
            systemLogService.log("TopUpPaymentService", "confirmFromReturn", "WARN", "Return URL signature invalid");
            throw new AppException(ErrorCode.PAYMENT_SIGNATURE_INVALID);
        }
        Payment payment = paymentRepository.findByProviderCodeAndProviderTxnId(PROVIDER, params.get("vnp_TxnRef"))
                .filter(this::isGatewayTopUp)
                .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
        return present(refreshFromGateway(payment, clientIp));
    }

    // IPN: follows the order VNPay documents (signature, order exists, amount, still pending) and answers with its codes.
    @Override
    public VnPayIpnResponse confirmFromIpn(Map<String, String> params) {
        log.info("[TopUpPaymentService.confirmFromIpn] IPN received");
        if (!properties.enabled()) {
            return new VnPayIpnResponse("99", "Gateway is disabled");
        }
        if (!VnPaySigner.verify(params, properties.hashSecret())) {
            log.warn("[TopUpPaymentService.confirmFromIpn] Signature check failed");
            systemLogService.log("TopUpPaymentService", "confirmFromIpn", "WARN", "IPN signature invalid");
            return new VnPayIpnResponse("97", "Invalid signature");
        }
        Payment payment = paymentRepository.findByProviderCodeAndProviderTxnId(PROVIDER, params.get("vnp_TxnRef"))
                .filter(this::isGatewayTopUp).orElse(null);
        if (payment == null) {
            return new VnPayIpnResponse("01", "Order not found");
        }
        long vnpAmount = parseLong(params.get("vnp_Amount"));
        if (vnpAmount != VnPaySigner.toVnpAmount(payment.getAmountVnd())) {
            log.warn("[TopUpPaymentService.confirmFromIpn] Amount mismatch for payment {}: gateway {}, order {}",
                    payment.getPaymentId(), vnpAmount, VnPaySigner.toVnpAmount(payment.getAmountVnd()));
            systemLogService.log("TopUpPaymentService", "confirmFromIpn", "WARN",
                    "IPN amount mismatch for payment " + payment.getPaymentId());
            return new VnPayIpnResponse("04", "Invalid amount");
        }
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return new VnPayIpnResponse("02", "Order already confirmed");
        }
        String responseCode = params.get("vnp_ResponseCode");
        String transactionStatus = params.get("vnp_TransactionStatus");
        Outcome outcome;
        if ("00".equals(responseCode) && "00".equals(transactionStatus)) {
            outcome = Outcome.SUCCESS;
        } else if ("24".equals(responseCode)) {
            outcome = Outcome.CANCELLED;
        } else {
            outcome = Outcome.FAILED;
        }
        applyOutcome(payment.getPaymentId(), outcome, vnpAmount);
        return new VnPayIpnResponse("00", "Confirm Success");
    }

    // Asks VNPay about a still-PENDING payment (when the gateway is on) and applies the answer; others are returned as they are.
    private Payment refreshFromGateway(Payment payment, String clientIp) {
        if (payment.getStatus() != PaymentStatus.PENDING) {
            return payment;
        }
        QueryResult result = properties.enabled()
                ? gatewayClient.queryTransaction(payment.getProviderTxnId(), payment.getCreatedAt(), clientIp)
                : QueryResult.unavailable();
        Outcome outcome = Outcome.UNKNOWN;
        if (result.lookupOk()) {
            outcome = switch (result.transactionStatus()) {
                case "00" -> Outcome.SUCCESS;
                case "02", "04", "07" -> Outcome.FAILED;
                default -> Outcome.UNKNOWN;
            };
        }
        return applyOutcome(payment.getPaymentId(), outcome, result.vnpAmount());
    }

    // The only place a payment leaves PENDING. It runs under a row lock, so an IPN and a Return call cannot both credit the
    // wallet, and a payment that is no longer PENDING is returned unchanged (idempotent, Q12).
    private Payment applyOutcome(UUID paymentId, Outcome outcome, long vnpAmount) {
        return transactionTemplate.execute(status -> {
            Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                    .orElseThrow(() -> new AppException(ErrorCode.TOPUP_REQUEST_NOT_FOUND));
            if (payment.getStatus() != PaymentStatus.PENDING) {
                return payment;
            }
            switch (outcome) {
                case SUCCESS -> {
                    if (vnpAmount != VnPaySigner.toVnpAmount(payment.getAmountVnd())) {
                        log.warn("[TopUpPaymentService.applyOutcome] Amount mismatch for payment {}, not credited", paymentId);
                        systemLogService.log("TopUpPaymentService", "applyOutcome", "WARN",
                                "Gateway amount differs from the order, payment " + paymentId + " not credited");
                        return payment;
                    }
                    credit(payment);
                }
                case CANCELLED -> finish(payment, PaymentStatus.CANCELLED);
                case FAILED -> finish(payment, PaymentStatus.FAILED);
                case UNKNOWN -> {
                    if (isExpired(payment)) {
                        finish(payment, PaymentStatus.FAILED);
                    }
                }
            }
            return payment;
        });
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
        response.setSandbox(properties.payUrl() != null && properties.payUrl().contains("sandbox"));
        return response;
    }

    private void requireGatewayEnabled() {
        if (!properties.enabled()) {
            log.warn("[TopUpPaymentService] The payment gateway is disabled");
            throw new AppException(ErrorCode.PAYMENT_GATEWAY_DISABLED);
        }
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return -1L;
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
