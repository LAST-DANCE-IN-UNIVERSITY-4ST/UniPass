package vn.unipass.service;

import java.util.UUID;
import vn.unipass.domain.ledger.BalanceCheckResult;
import vn.unipass.domain.ledger.LedgerEntryRecord;
import vn.unipass.domain.ledger.LedgerSource;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/**
 * The only place that writes the ledger: every line (top-up, reversal, and later hold, release, charge) comes through
 * {@link #post} so the rule "a ledger line and its balance change in one transaction" lives once.
 * No HTTP endpoint on purpose (UNI-26 Q3 (a), Q6 (a)). Source: docs/database/05-account-wallet.md §4.2, §4.5.
 */
public interface LedgerService {

    /**
     * Writes one line and changes the balance in the same transaction. A CR that would pass the long range fails with
     * INVALID_MONEY_AMOUNT; a DR that would take the balance below -OverdraftLimitVnd fails with INSUFFICIENT_BALANCE.
     * The amount must be above 0 and the type must not be REVERSAL (use {@link #reverseEntry}); otherwise IllegalArgumentException.
     */
    LedgerEntryRecord post(UUID transitAccountId, LedgerEntryType type, LedgerDirection direction, long amountVnd,
            LedgerSource source);

    /**
     * Fixes a wrong line without touching it: writes a REVERSAL line with the opposite direction and the same amount and
     * source, pointing at the original. A line is reversed once, a REVERSAL cannot be reversed, and a reversal that would
     * take the balance below -OverdraftLimitVnd is refused. The reason goes to tblSystemLog (Q4).
     */
    LedgerEntryRecord reverseEntry(long ledgerEntryId, String reason);

    /** Compares the balance with the sum of CR minus the sum of DR; a mismatch is logged as ERROR to tblSystemLog (Q6 (a)). */
    BalanceCheckResult checkBalance(UUID transitAccountId);
}
