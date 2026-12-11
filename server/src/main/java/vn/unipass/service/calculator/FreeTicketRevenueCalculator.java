package vn.unipass.service.calculator;

import java.math.BigInteger;
import vn.unipass.domain.clearing.FreeTicketMonthFigures;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Revenue of the free-ticket riders of one month, as pure integer maths (QĐ 3316 mục 3.3):
 * DT_free = (average distance of free riders ÷ average distance of month-pass riders) × average priority month price, and the
 * total = DT_free × the number of free riders who rode. Both averages are per person, so the persons cancel and the division
 * happens once, at the end, on the totals: DT_free = floor(totalFreeM × monthPersons × price ÷ (freePersons × totalMonthM)).
 * Only that last step rounds, and it rounds down to the VND (SPECS Q7). No Spring, no I/O.
 * Source: .vibe/UNI-99/SPECS.md Q4, Q5, Q6a, Q7, Q8, Q10, Q15; docs/database/08-revenue-clearing.md §1, §4.5.
 */
public final class FreeTicketRevenueCalculator {

    private FreeTicketRevenueCalculator() {}

    /**
     * The month's figures. No free rider rode: value and total are 0 and the month-pass side is not needed (Q10). Free riders but no
     * month-pass rider, or month-pass riders who rode less than 1 m each on average, cannot be compared: refused (Q10).
     */
    public static FreeTicketMonthFigures calculate(long totalDistanceFreeM, int freePersons, long totalDistanceMonthPassM,
            int monthPassPersons, long priorityPriceVnd) {
        if (totalDistanceFreeM < 0 || freePersons < 0 || totalDistanceMonthPassM < 0 || monthPassPersons < 0 || priorityPriceVnd < 0) {
            throw new IllegalArgumentException("Distances, persons and price must not be negative");
        }
        long avgFree = freePersons == 0 ? 0L : totalDistanceFreeM / freePersons;
        long avgMonth = monthPassPersons == 0 ? 0L : totalDistanceMonthPassM / monthPassPersons;
        if (freePersons == 0) {
            return new FreeTicketMonthFigures(totalDistanceFreeM, 0, totalDistanceMonthPassM, monthPassPersons, priorityPriceVnd,
                    avgFree, avgMonth, 0L, 0L);
        }
        if (avgMonth == 0) {
            throw new AppException(ErrorCode.FREE_SUBSIDY_COHORT_EMPTY);
        }
        BigInteger numerator = BigInteger.valueOf(totalDistanceFreeM).multiply(BigInteger.valueOf(monthPassPersons))
                .multiply(BigInteger.valueOf(priorityPriceVnd));
        BigInteger denominator = BigInteger.valueOf(freePersons).multiply(BigInteger.valueOf(totalDistanceMonthPassM));
        long valuePerTicket = numerator.divide(denominator).longValueExact();
        long total = Math.multiplyExact(valuePerTicket, (long) freePersons);
        return new FreeTicketMonthFigures(totalDistanceFreeM, freePersons, totalDistanceMonthPassM, monthPassPersons, priorityPriceVnd,
                avgFree, avgMonth, valuePerTicket, total);
    }
}
