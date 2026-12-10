package vn.unipass.domain.clearing;

/**
 * The revenue of one operator in one run version, split by ticket kind, in VND (integers). Free revenue is the free-card subsidy plus
 * the Ring 1 subsidy. The total is the five columns added up and nothing else (no adjustment, deduction or cash), so build the value
 * through {@link #of}. Source: .vibe/UNI-99-ui/SPECS.md §1B, Q4, Q5, Q6, Q9.
 */
public record StatementRevenueBreakdown(long singleRideVnd, long dayPassVnd, long weekPassVnd, long monthPassVnd, long freeVnd,
        long totalVnd) {

    public static final StatementRevenueBreakdown ZERO = of(0L, 0L, 0L, 0L, 0L);

    /** Builds the breakdown and its total from the five columns (SPECS Q9). */
    public static StatementRevenueBreakdown of(long singleRideVnd, long dayPassVnd, long weekPassVnd, long monthPassVnd, long freeVnd) {
        long total = Math.addExact(Math.addExact(Math.addExact(Math.addExact(singleRideVnd, dayPassVnd), weekPassVnd), monthPassVnd),
                freeVnd);
        return new StatementRevenueBreakdown(singleRideVnd, dayPassVnd, weekPassVnd, monthPassVnd, freeVnd, total);
    }
}
