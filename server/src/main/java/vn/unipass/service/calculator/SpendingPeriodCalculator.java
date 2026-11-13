package vn.unipass.service.calculator;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Period rules of the spending statistics (UNI-89 PLAN §2). Pure rule, no Spring and no I/O.
 * The previous period has the same number of days and ends the day before the period starts. The chart is bucketed by
 * day for a period of at most 31 days, by month otherwise. A period is at most 366 days.
 */
public final class SpendingPeriodCalculator {

    /** Longest period a caller may ask for (technical guard, UNI-89 PLAN §2). */
    public static final int MAX_DAYS = 366;

    private static final int DAY_BUCKET_LIMIT = 31;

    private SpendingPeriodCalculator() {
    }

    /** Number of days from..to, both included. */
    public static long days(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to) + 1;
    }

    /** True when the period is well formed: from is not after to, and it is at most {@link #MAX_DAYS} days. */
    public static boolean isValid(LocalDate from, LocalDate to) {
        return from != null && to != null && !from.isAfter(to) && days(from, to) <= MAX_DAYS;
    }

    /** The period of the same length that ends the day before {@code from}: [start, end]. */
    public static LocalDate[] previousWindow(LocalDate from, LocalDate to) {
        long length = days(from, to);
        return new LocalDate[] {from.minusDays(length), from.minusDays(1)};
    }

    /** "DAY" for a period of 31 days or shorter, "MONTH" for a longer one. */
    public static String granularity(LocalDate from, LocalDate to) {
        return days(from, to) <= DAY_BUCKET_LIMIT ? "DAY" : "MONTH";
    }
}
