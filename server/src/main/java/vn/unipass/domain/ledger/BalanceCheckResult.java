package vn.unipass.domain.ledger;

import java.util.UUID;

/**
 * Result of comparing a balance with its ledger: balance against the sum of CR minus the sum of DR.
 * differenceVnd is balance minus ledger sum. Source: docs/database/05-account-wallet.md §4.2; UNI-26 Q6 (a), D4.
 */
public record BalanceCheckResult(UUID transitAccountId, long balanceVnd, long ledgerSumVnd, boolean matches,
        long differenceVnd) {

    /** Throws ArithmeticException when the difference does not fit a long, never a wrong number. */
    public static BalanceCheckResult of(UUID transitAccountId, long balanceVnd, long ledgerSumVnd) {
        long difference = Math.subtractExact(balanceVnd, ledgerSumVnd);
        return new BalanceCheckResult(transitAccountId, balanceVnd, ledgerSumVnd, difference == 0, difference);
    }
}
