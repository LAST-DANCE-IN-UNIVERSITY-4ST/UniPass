package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.PaymentProperties;
import vn.unipass.config.ZaloPayProperties;
import vn.unipass.domain.idempotency.IdempotencyRequest;
import vn.unipass.domain.idempotency.IdempotentResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.wallet.LedgerEntryResponse;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.AccountBalance;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerCategory;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.TopUpChannel;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.LedgerEntryMapper;
import vn.unipass.mapper.WalletMapper;
import vn.unipass.repository.AccountBalanceRepository;
import vn.unipass.repository.LedgerEntryJdbcRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.RideJdbcRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.IdempotencyService;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.LedgerService;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.WalletPinService;
import vn.unipass.service.WalletService;
import vn.unipass.service.calculator.LedgerCategoryRules;
import vn.unipass.util.MoneyUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class WalletServiceImpl implements WalletService {

    AccountBalanceRepository accountBalanceRepository;
    TransitAccountRepository transitAccountRepository;
    PaymentRepository paymentRepository;
    LedgerEntryJdbcRepository ledgerEntryJdbcRepository;
    RideJdbcRepository rideJdbcRepository;
    LedgerService ledgerService;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    IdempotencyService idempotencyService;
    SystemLogService systemLogService;
    WalletPinService walletPinService;
    WalletMapper walletMapper;
    LedgerEntryMapper ledgerEntryMapper;
    Clock clock;
    PaymentProperties paymentProperties;
    ZaloPayProperties zaloPayProperties;
    NotificationPublisher notificationPublisher;

    // Only the owner reads the balance of an account (UNI-26 Q2 (a), Q10).
    @Override
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID transitAccountId) {
        log.info("[WalletService.getBalance] Querying balance for transitAccountId: {}", transitAccountId);
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "getBalance");

        // The balance row is created on the first posting (UNI-26 Q7). A read before that is 0 VND,
        // so the rider can open the top-up form. 404 stays only when the transit account does not exist.
        AccountBalance balance = accountBalanceRepository.findById(transitAccountId).orElse(null);
        WalletBalanceResponse response = balance == null
                ? WalletBalanceResponse.builder()
                        .transitAccountId(transitAccountId)
                        .balanceVnd(0L)
                        .overdraftLimitVnd(0L)
                        .build()
                : walletMapper.toBalanceResponse(balance, null);

        long openHoldVnd = ledgerEntryJdbcRepository.sumOpenHoldVnd(transitAccountId);
        long balanceVnd = response.getBalanceVnd();
        log.info("[WalletService.getBalance] Found balance: {} VND, open hold: {} VND for transitAccountId: {}",
                balanceVnd, openHoldVnd, transitAccountId);
        systemLogService.log("WalletService", "getBalance", "INFO",
                "Retrieved balance: " + balanceVnd + " VND, openHold: " + openHoldVnd
                        + " VND for account: " + transitAccountId);
        response.setOpenHoldVnd(openHoldVnd);
        response.setTopUpChannel(TopUpChannel.choose(zaloPayProperties.configured(), zaloPayProperties.sandbox(),
                paymentProperties.directTopUpEnabled()));
        return response;
    }

    // Runs the top-up once per Idempotency-Key: a repeat with the same key and amount replays the first result instead of
    // adding the money twice (UNI-72 Q8; was CVE-worthy before — the key was stored but never checked).
    // No @Transactional here: IdempotencyService.execute already opens the one transaction the command runs in,
    // same as TicketOrderServiceImpl.createOrder (UNI-29) — a second one here would only nest redundantly.
    @Override
    public IdempotentResult<WalletBalanceResponse> topUp(UUID transitAccountId, TopUpRequest request, String idempotencyKey) {
        log.info("[WalletService.topUp] Initiating top-up for account: {}, requested amount: {} VND",
                transitAccountId, request.getAmountVnd());
        // The direct top-up credits the wallet with no gateway, so it is off unless the env switch is on (UNI-79 Q22 = B).
        if (!paymentProperties.directTopUpEnabled()) {
            log.warn("[WalletService.topUp] Direct top-up is disabled, use the payment gateway");
            throw new AppException(ErrorCode.DIRECT_TOPUP_DISABLED);
        }
        UUID userId = currentUserService.currentUserId();
        long amount = MoneyUtils.requireValidVnd(request.getAmountVnd());
        if (amount % 1_000 != 0) {
            log.warn("[WalletService.topUp] Amount {} is not a multiple of 1,000 VND", amount);
            throw new AppException(ErrorCode.INVALID_MONEY_AMOUNT);
        }
        String fingerprint = transitAccountId + "|" + amount;
        IdempotencyRequest idempotency = new IdempotencyRequest(IdempotencyScope.WALLET_TOPUP, userId, idempotencyKey,
                fingerprint, HttpStatus.OK.value());
        return idempotencyService.execute(idempotency, WalletBalanceResponse.class,
                () -> doTopUp(userId, transitAccountId, amount, request.getPin()));
    }

    // A top-up is one payment line plus one TOPUP ledger line plus the new balance, all in this transaction (spec 1.1, 1.3).
    // Checked in order: ownership, account status, then the PIN — a suspended or closed account is refused its own way
    // (WALLET_NOT_ACTIVE) before asking for a PIN that account may never have set up. The PIN check stays inside this
    // supplier: a wrong PIN rolls the transaction (and the idempotency key row) back, so a retry with the same key runs
    // this again instead of replaying a stored failure (UNI-75 Q8, Q9; IdempotencyServiceImpl "FAILED is never written
    // here... if one is found the command runs again").
    private WalletBalanceResponse doTopUp(UUID userId, UUID transitAccountId, long amount, String pin) {
        TransitAccount account = requireOwnedAccount(userId, transitAccountId, "topUp");
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[WalletService.topUp] Account {} is {}, top-up refused", transitAccountId, account.getStatus());
            systemLogService.log("WalletService", "topUp", "WARN",
                    "Top-up refused, account " + transitAccountId + " is " + account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }
        walletPinService.verifyPin(transitAccountId, pin);

        // No payment gateway yet: the top-up is recorded as a payment that already succeeded (Q1 (a)).
        OffsetDateTime now = OffsetDateTime.now(clock);
        Payment payment = paymentRepository.saveAndFlush(Payment.builder()
                .paymentId(UUID.randomUUID())
                .transitAccountId(transitAccountId)
                .purpose(PaymentPurpose.WALLET_TOPUP)
                .method(PaymentMethod.PAYMENT_GATEWAY)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(amount)
                .paidAt(now)
                .createdBy(userId)
                .updatedBy(userId)
                .build());

        LedgerEntryRecord entry = ledgerService.post(transitAccountId, LedgerEntryType.TOPUP, LedgerDirection.CR, amount,
                LedgerSource.ofPayment(payment.getPaymentId()));
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());

        // Tells the wallet owner in the app only; the receipt email stays with TopUpReceiptMailer (UNI-81 Q9 A, Q17).
        if (account.getPassengerId() != null) {
            notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.WALLET_TOPUP, account.getPassengerId(),
                    Map.of("method", "nạp trực tiếp", "paidAt", NotificationFormats.dateTime(now)),
                    Map.of("amount", amount, "balance", entry.balanceAfterVnd()), Map.of("transitAccountId", transitAccountId.toString())));
        }
        log.info("[WalletService.topUp] Top-up successful for account: {}, added: {} VND, new balance: {} VND",
                transitAccountId, amount, entry.balanceAfterVnd());
        systemLogService.log("WalletService", "topUp", "INFO", "Top-up +" + amount + " VND for account: "
                + transitAccountId + ", newBalance=" + entry.balanceAfterVnd() + " VND, ledgerEntryId="
                + entry.ledgerEntryId());

        AccountBalance balance = accountBalanceRepository.findById(transitAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        WalletBalanceResponse response = walletMapper.toBalanceResponse(balance, entry.ledgerEntryId());
        response.setOpenHoldVnd(ledgerEntryJdbcRepository.sumOpenHoldVnd(transitAccountId));
        response.setPostedAmountVnd(entry.amountVnd());
        return response;
    }

    private static final int MAX_LEDGER_PAGE_SIZE = 100;

    // The caller's own statement, newest PostedAt first, optionally bounded by [from, to] (UNI-72 Q7).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<LedgerEntryResponse> getLedger(UUID transitAccountId, OffsetDateTime from, OffsetDateTime to,
            LedgerEntryType entryType, LedgerCategory category, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = size < 1 ? 20 : Math.min(size, MAX_LEDGER_PAGE_SIZE);
        log.info("[WalletService.getLedger] account={}, from={}, to={}, entryType={}, category={}, page={}, size={}",
                transitAccountId, from, to, entryType, category, safePage, safeSize);
        if (from != null && to != null && from.isAfter(to)) {
            log.warn("[WalletService.getLedger] from {} is after to {}", from, to);
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "getLedger");

        List<LedgerEntryRecord> lines = ledgerEntryJdbcRepository.listForStatement(transitAccountId, from, to, entryType);
        List<LedgerEntryResponse> presented = WalletStatementComposer.present(lines,
                        rideJdbcRepository.findPlacesByAccount(transitAccountId), ledgerEntryMapper, entryType == null)
                .stream()
                .filter(card -> LedgerCategoryRules.matches(category, card.getCardKind(), card.getEntryType()))
                .toList();
        int fromIndex = Math.min(safePage * safeSize, presented.size());
        int toIndex = Math.min(fromIndex + safeSize, presented.size());
        List<LedgerEntryResponse> items = List.copyOf(presented.subList(fromIndex, toIndex));

        systemLogService.log("WalletService", "getLedger", "INFO",
                "Listed " + items.size() + " of " + presented.size() + " statement lines for account: " + transitAccountId);
        return PageResponse.<LedgerEntryResponse>builder()
                .page(safePage)
                .size(safeSize)
                .totalElements(presented.size())
                .totalPages((int) Math.ceil(presented.size() / (double) safeSize))
                .items(items)
                .build();
    }

    // 404 when the account does not exist, then 403 when the caller is not its owner (UNI-26 D1).
    private TransitAccount requireOwnedAccount(UUID userId, UUID transitAccountId, String method) {
        TransitAccount account = transitAccountRepository.findById(transitAccountId)
                .orElseThrow(() -> {
                    log.warn("[WalletService.{}] No transit account {}", method, transitAccountId);
                    systemLogService.log("WalletService", method, "WARN", "Wallet not found: " + transitAccountId);
                    return new AppException(ErrorCode.WALLET_NOT_FOUND);
                });
        if (!accountOwnership.isOwner(userId, transitAccountId)) {
            log.warn("[WalletService.{}] User {} does not own account {}", method, userId, transitAccountId);
            systemLogService.log("WalletService", method, "WARN",
                    "User " + userId + " is not the owner of account " + transitAccountId);
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        return account;
    }
}
