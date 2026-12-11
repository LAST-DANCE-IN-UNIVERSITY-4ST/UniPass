package vn.unipass.service.calculator;

import java.util.List;
import vn.unipass.domain.clearing.StatementRevenueBreakdown;
import vn.unipass.enums.RevenueClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Splits the credit lines of one operator into the revenue columns of the overview table, as pure integer sums: single ride, day,
 * week and month pass (by the duration unit of the ticket product) and free (free-card subsidy plus Ring 1 subsidy). Adjustment,
 * deduction and cash lines belong to no column. No Spring, no I/O.
 * Source: .vibe/UNI-99-ui/SPECS.md §1B, Q4, Q5, Q6, Q8, Q9.
 */
public final class StatementRevenueCalculator {

    private static final String DAY = "DAY";
    private static final String WEEK = "WEEK";
    private static final String MONTH = "MONTH";

    private StatementRevenueCalculator() {}

    /** One grouped amount: a revenue class, the duration unit of the ticket product (pass lines only), and the sum in VND. */
    public record Row(RevenueClass revenueClass, String durationUnit, long amountVnd) {}

    /**
     * Adds the rows into the five columns. A pass line whose product duration is not DAY, WEEK or MONTH (or has no product) is refused,
     * so that the total never silently loses money (SPECS Q8; PLAN part B step 3).
     */
    public static StatementRevenueBreakdown of(List<Row> rows) {
        long singleRide = 0L;
        long day = 0L;
        long week = 0L;
        long month = 0L;
        long free = 0L;
        for (Row row : rows) {
            switch (row.revenueClass()) {
                case SINGLE_RIDE -> singleRide = Math.addExact(singleRide, row.amountVnd());
                case FREE_IMPUTED, RING1_SUBSIDY -> free = Math.addExact(free, row.amountVnd());
                case PASS_DIRECT, PASS_PRORATA -> {
                    String unit = row.durationUnit() == null ? "" : row.durationUnit().trim().toUpperCase();
                    switch (unit) {
                        case DAY -> day = Math.addExact(day, row.amountVnd());
                        case WEEK -> week = Math.addExact(week, row.amountVnd());
                        case MONTH -> month = Math.addExact(month, row.amountVnd());
                        default -> throw new AppException(ErrorCode.STATEMENT_REVENUE_PASS_UNIT_UNKNOWN);
                    }
                }
                default -> { }
            }
        }
        return StatementRevenueBreakdown.of(singleRide, day, week, month, free);
    }
}
