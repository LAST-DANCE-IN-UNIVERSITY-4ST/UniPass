package vn.unipass.service.impl;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.Clock;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.ledger.BalanceCheckResult;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.AccountBalanceJdbcRepository;
import vn.unipass.repository.LedgerEntryJdbcRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.LedgerService;
import vn.unipass.service.SystemLogService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LedgerServiceImpl implements LedgerService {

    LedgerEntryJdbcRepository ledgerEntryRepository;
    AccountBalanceJdbcRepository accountBalanceRepository;
    TransitAccountRepository transitAccountRepository;
    SystemLogService systemLogService;
    Clock clock;

    // The one write path: balance first (it enforces the limits), then the line, then the pointer (05 §4.2).
    @Override
    @Transactional
    public LedgerEntryRecord post(UUID transitAccountId, LedgerEntryType type, LedgerDirection direction,
            long amountVnd, LedgerSource source) {
        log.info("[LedgerService.post] {} {} {} VND for account {}", type, direction, amountVnd, transitAccountId);
        if (type == LedgerEntryType.REVERSAL) {
            throw new IllegalArgumentException("A reversal line is written by reverseEntry only");
        }
        return append(transitAccountId, type, direction, amountVnd, source, null, null);
    }

    @Override
    @Transactional
    public LedgerEntryRecord reverseEntry(long ledgerEntryId, String reason) {
        log.info("[LedgerService.reverseEntry] Reversing ledger line {}", ledgerEntryId);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reversal needs a reason");
        }
        LedgerEntryRecord original = ledgerEntryRepository.findById(ledgerEntryId)
                .orElseThrow(() -> new AppException(ErrorCode.LEDGER_ENTRY_NOT_FOUND));
        if (!original.entryType().isReversible()) {
            throw new AppException(ErrorCode.LEDGER_ENTRY_NOT_REVERSIBLE);
        }
        // The lock makes two reversals of the same line queue up, so the second one sees the first (Q4 (2)).
        accountBalanceRepository.ensureRow(original.transitAccountId(), OffsetDateTime.now(clock));
        accountBalanceRepository.lock(original.transitAccountId());
        if (ledgerEntryRepository.existsReversalOf(ledgerEntryId)) {
            throw new AppException(ErrorCode.LEDGER_ENTRY_ALREADY_REVERSED);
        }

        LedgerEntryRecord reversal = append(original.transitAccountId(), LedgerEntryType.REVERSAL,
                original.direction().opposite(), original.amountVnd(), original.source(), original.ledgerEntryId(),
                original.businessDate());
        systemLogService.log("LedgerService", "reverseEntry", "INFO", "Ledger line " + ledgerEntryId
                + " reversed by line " + reversal.ledgerEntryId() + ", reason: " + reason.strip());
        return reversal;
    }

    @Override
    @Transactional(readOnly = true)
    public BalanceCheckResult checkBalance(UUID transitAccountId) {
        log.info("[LedgerService.checkBalance] Checking account {}", transitAccountId);
        if (!transitAccountRepository.existsById(transitAccountId)) {
            throw new AppException(ErrorCode.WALLET_NOT_FOUND);
        }
        long balance = accountBalanceRepository.findBalance(transitAccountId).orElse(0L);
        long ledgerSum = ledgerEntryRepository.sumSignedByAccount(transitAccountId);
        BalanceCheckResult result = BalanceCheckResult.of(transitAccountId, balance, ledgerSum);
        if (!result.matches()) {
            log.error("[LedgerService.checkBalance] Balance {} differs from ledger sum {} by {} for account {}",
                    balance, ledgerSum, result.differenceVnd(), transitAccountId);
            systemLogService.log("LedgerService", "checkBalance", "ERROR", "Balance " + balance + " VND differs from ledger sum "
                    + ledgerSum + " VND by " + result.differenceVnd() + " VND for account " + transitAccountId);
        }
        return result;
    }

    private LedgerEntryRecord append(UUID transitAccountId, LedgerEntryType type, LedgerDirection direction,
            long amountVnd, LedgerSource source, Long reversalOfId, LocalDate reversalOfBusinessDate) {
        if (amountVnd <= 0) {
            throw new IllegalArgumentException("A ledger amount must be above 0 VND");
        }
        if (!transitAccountRepository.existsById(transitAccountId)) {
            throw new AppException(ErrorCode.WALLET_NOT_FOUND);
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        accountBalanceRepository.ensureRow(transitAccountId, now);
        long balanceAfter = (direction == LedgerDirection.CR
                ? accountBalanceRepository.credit(transitAccountId, amountVnd, now)
                : accountBalanceRepository.debit(transitAccountId, amountVnd, now))
                .orElseThrow(() -> direction == LedgerDirection.CR
                        ? new AppException(ErrorCode.INVALID_MONEY_AMOUNT, "Số dư mới vượt giới hạn số nguyên cho phép")
                        : new AppException(ErrorCode.INSUFFICIENT_BALANCE));

        LocalDate businessDate = LedgerBusinessDate.of(now.toInstant());
        long ledgerEntryId = ledgerEntryRepository.insert(businessDate, now, transitAccountId, type, direction,
                amountVnd, balanceAfter, source, reversalOfId, reversalOfBusinessDate);
        accountBalanceRepository.setLastLedgerEntry(transitAccountId, ledgerEntryId);
        return new LedgerEntryRecord(ledgerEntryId, businessDate, now, transitAccountId, type, direction, amountVnd,
                balanceAfter, source, reversalOfId, reversalOfBusinessDate);
    }
}
