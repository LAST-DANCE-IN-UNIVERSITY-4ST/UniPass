package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.dto.request.wallet.TopUpRequest;
import vn.unipass.dto.response.wallet.WalletBalanceResponse;
import vn.unipass.entity.AccountBalance;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TransitAccount;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AccountBalanceRepository;
import vn.unipass.repository.PaymentRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.WalletService;
import vn.unipass.util.MoneyUtils;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class WalletServiceImpl implements WalletService {

    AccountBalanceRepository accountBalanceRepository;
    TransitAccountRepository transitAccountRepository;
    PaymentRepository paymentRepository;
    LedgerService ledgerService;
    AccountOwnership accountOwnership;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    // Only the owner reads the balance of an account (UNI-26 Q2 (a), Q10).
    @Override
    @Transactional(readOnly = true)
    public WalletBalanceResponse getBalance(UUID transitAccountId) {
        log.info("[WalletService.getBalance] Querying balance for transitAccountId: {}", transitAccountId);
        UUID userId = currentUserService.currentUserId();
        requireOwnedAccount(userId, transitAccountId, "getBalance");

        AccountBalance balance = accountBalanceRepository.findById(transitAccountId)
                .orElseThrow(() -> {
                    log.warn("[WalletService.getBalance] Wallet not found for transitAccountId: {}", transitAccountId);
                    systemLogService.log("WalletService", "getBalance", "WARN", "Wallet not found: " + transitAccountId);
                    return new AppException(ErrorCode.WALLET_NOT_FOUND);
                });

        log.info("[WalletService.getBalance] Found balance: {} VND for transitAccountId: {}",
                balance.getBalanceVnd(), transitAccountId);
        systemLogService.log("WalletService", "getBalance", "INFO",
                "Retrieved balance: " + balance.getBalanceVnd() + " VND for account: " + transitAccountId);

        return toResponse(balance, null);
    }

    // A top-up is one payment line plus one TOPUP ledger line plus the new balance, all in this transaction (spec 1.1, 1.3).
    @Override
    @Transactional
    public WalletBalanceResponse topUp(UUID transitAccountId, TopUpRequest request) {
        log.info("[WalletService.topUp] Initiating top-up for account: {}, requested amount: {} VND",
                transitAccountId, request.getAmountVnd());
        UUID userId = currentUserService.currentUserId();
        long amount = MoneyUtils.requireValidVnd(request.getAmountVnd());

        TransitAccount account = requireOwnedAccount(userId, transitAccountId, "topUp");
        if (account.getStatus() != TransitAccountStatus.ACTIVE) {
            log.warn("[WalletService.topUp] Account {} is {}, top-up refused", transitAccountId, account.getStatus());
            systemLogService.log("WalletService", "topUp", "WARN",
                    "Top-up refused, account " + transitAccountId + " is " + account.getStatus());
            throw new AppException(ErrorCode.WALLET_NOT_ACTIVE);
        }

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
                .providerTxnId(request.getIdempotencyKey())
                .paidAt(now)
                .createdBy(userId)
                .updatedBy(userId)
                .build());

        LedgerEntryRecord entry = ledgerService.post(transitAccountId, LedgerEntryType.TOPUP, LedgerDirection.CR, amount,
                LedgerSource.ofPayment(payment.getPaymentId()));
        payment.setLedgerEntryId(entry.ledgerEntryId());
        payment.setLedgerBusinessDate(entry.businessDate());

        log.info("[WalletService.topUp] Top-up successful for account: {}, added: {} VND, new balance: {} VND",
                transitAccountId, amount, entry.balanceAfterVnd());
        systemLogService.log("WalletService", "topUp", "INFO", "Top-up +" + amount + " VND for account: "
                + transitAccountId + ", newBalance=" + entry.balanceAfterVnd() + " VND, ledgerEntryId="
                + entry.ledgerEntryId());

        AccountBalance balance = accountBalanceRepository.findById(transitAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.WALLET_NOT_FOUND));
        return toResponse(balance, entry.ledgerEntryId());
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

    private WalletBalanceResponse toResponse(AccountBalance balance, Long ledgerEntryId) {
        return WalletBalanceResponse.builder()
                .transitAccountId(balance.getTransitAccountId())
                .balanceVnd(balance.getBalanceVnd())
                .overdraftLimitVnd(balance.getOverdraftLimitVnd())
                .updatedAt(balance.getUpdatedAt())
                .ledgerEntryId(ledgerEntryId)
                .build();
    }
}
