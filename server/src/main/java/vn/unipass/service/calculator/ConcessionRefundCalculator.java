package vn.unipass.service.calculator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthShare;
import vn.unipass.service.calculator.DtiAllocationCalculator.MonthWindow;

/**
 * Pure integer rules of the refund paid when a concession is approved after a month pass was bought. No Spring, no I/O, no clock.
 * Source: .vibe/UNI-90/SPECS.md sections 4b and 4c; rounding down (FLOOR) confirmed by the human on 17/11/2026.
 */
public final class ConcessionRefundCalculator {

    private ConcessionRefundCalculator() {}

    /** The price difference the rider overpaid: standard price minus the concession price, never below zero. Source: UNI-90 SPECS 4c rule 1. */
    public static long differenceVnd(long standardPriceVnd, long concessionPriceVnd) {
        if (standardPriceVnd < 0 || concessionPriceVnd < 0) {
            throw new IllegalArgumentException("A price cannot be negative");
        }
        return Math.max(0L, standardPriceVnd - concessionPriceVnd);
    }

    /**
     * Days of validity on or after the approval day. Effective day k is activation + (k - 1), k = 1..validityDays, the same
     * counting as the allocation windows. Source: UNI-90 SPECS 4c rule 2 (N); DtiAllocationCalculator.monthlyWindows.
     */
    public static int daysFromApproval(LocalDate activationDate, int validityDays, LocalDate approvalDate) {
        if (validityDays <= 0) {
            throw new IllegalArgumentException("validityDays must be positive");
        }
        LocalDate lastDay = activationDate.plusDays(validityDays - 1L);
        if (approvalDate.isAfter(lastDay)) {
            return 0;
        }
        LocalDate firstCounted = approvalDate.isAfter(activationDate) ? approvalDate : activationDate;
        return (int) (lastDay.toEpochDay() - firstCounted.toEpochDay()) + 1;
    }

    /**
     * The refund: the whole difference for a pass not yet tapped, else FLOOR(difference x days from approval / validity days).
     * Source: UNI-90 SPECS 4c rule 2.
     */
    public static long refundVnd(long differenceVnd, int daysFromApproval, int validityDays, boolean notYetActivated) {
        if (differenceVnd < 0 || daysFromApproval < 0 || validityDays <= 0 || daysFromApproval > validityDays) {
            throw new IllegalArgumentException("Invalid refund inputs");
        }
        if (notYetActivated) {
            return differenceVnd;
        }
        return Math.floorDiv(Math.multiplyExact(differenceVnd, (long) daysFromApproval), (long) validityDays);
    }

    /**
     * Splits the refund across the monthly windows by the days that fall on or after {@code effectiveFrom}, largest remainder,
     * a tie going to the earlier window; a window with no such day gets 0, and the shares add up to the refund.
     * Source: UNI-90 SPECS 4c rule 4 (R12); DtiAllocationCalculator.splitByDays.
     */
    public static List<MonthShare> refundShareByWindow(long refundVnd, List<MonthWindow> windows, LocalDate effectiveFrom) {
        List<MonthWindow> counted = new ArrayList<>();
        for (MonthWindow window : windows) {
            counted.add(new MonthWindow(window.windowStart(), window.windowEnd(), daysOnOrAfter(window, effectiveFrom)));
        }
        return DtiAllocationCalculator.splitByDays(refundVnd, counted);
    }

    /**
     * The amount of a window kept for the operators: the window's share of the price minus the window's share of the refund.
     * A refund share above the window amount is cut to the window amount, so the result is never negative.
     */
    public static long netWindowAmountVnd(long windowAmountVnd, long windowRefundVnd) {
        return windowAmountVnd - Math.min(windowAmountVnd, windowRefundVnd);
    }

    // Days of the window that are on or after the effective date.
    private static int daysOnOrAfter(MonthWindow window, LocalDate effectiveFrom) {
        if (effectiveFrom == null || !effectiveFrom.isAfter(window.windowStart())) {
            return window.dayCount();
        }
        if (effectiveFrom.isAfter(window.windowEnd())) {
            return 0;
        }
        return (int) (window.windowEnd().toEpochDay() - effectiveFrom.toEpochDay()) + 1;
    }
}
