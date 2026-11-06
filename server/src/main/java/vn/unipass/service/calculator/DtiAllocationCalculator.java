package vn.unipass.service.calculator;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/**
 * Pure integer rules of the DTi split and the monthly window split. No Spring, no I/O.
 * Source: docs/database/08-revenue-clearing.md §1, §4.3, §4.4; srs-08 UP-CLR-03..05, 09..11.
 */
public final class DtiAllocationCalculator {

    private DtiAllocationCalculator() {}

    /** WeightMilli of one route: a × BaseFareVnd × 1000 + distanceM × PerKmVnd (08 §1, §4.4). */
    public static long weightMilli(int boardingsCount, long distanceM, int baseFareVnd, int perKmVnd) {
        return (long) boardingsCount * baseFareVnd * 1000L + distanceM * perKmVnd;
    }

    /**
     * Splits a price across routes by weight: floor each share, then give 1đ to the largest-remainder routes, a tie
     * going to the smaller RouteId (08 §4.4 "Làm tròn phần dư lớn nhất"). The sum of shares always equals priceVnd.
     */
    public static List<RouteShare> splitByWeight(long priceVnd, List<RouteWeight> weights) {
        List<RouteWeight> sorted = weights.stream().sorted(Comparator.comparingInt(RouteWeight::routeId)).toList();
        long[] amounts = largestRemainderSplit(priceVnd, sorted.stream().mapToLong(RouteWeight::weightMilli).toArray());
        List<RouteShare> shares = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            shares.add(new RouteShare(sorted.get(i).routeId(), amounts[i]));
        }
        return shares;
    }

    /**
     * The monthly windows a time pass's validity touches: effective day k is activatedAt + (k - 1), k = 1..validityDays,
     * grouped by calendar month (08 §4.3 mục 1, 2; UNI-31 ActivatedAt).
     */
    public static List<MonthWindow> monthlyWindows(OffsetDateTime activatedAt, short validityDays) {
        LocalDate start = activatedAt.toLocalDate();
        List<MonthWindow> windows = new ArrayList<>();
        LocalDate windowStart = start;
        YearMonth currentMonth = YearMonth.from(start);
        int dayCount = 0;
        for (int k = 0; k < validityDays; k++) {
            LocalDate day = start.plusDays(k);
            YearMonth month = YearMonth.from(day);
            if (!month.equals(currentMonth)) {
                windows.add(new MonthWindow(windowStart, start.plusDays(k - 1), dayCount));
                windowStart = day;
                currentMonth = month;
                dayCount = 0;
            }
            dayCount++;
        }
        windows.add(new MonthWindow(windowStart, start.plusDays(validityDays - 1), dayCount));
        return windows;
    }

    /**
     * Splits a price across monthly windows by day count: same largest-remainder rule as {@link #splitByWeight}, a tie
     * going to the earlier WindowStart (08 §4.3 mục 3). The sum of shares always equals priceVnd.
     */
    public static List<MonthShare> splitByDays(long priceVnd, List<MonthWindow> windows) {
        List<MonthWindow> sorted = windows.stream().sorted(Comparator.comparing(MonthWindow::windowStart)).toList();
        long[] amounts = largestRemainderSplit(priceVnd, sorted.stream().mapToLong(w -> (long) w.dayCount()).toArray());
        List<MonthShare> shares = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            MonthWindow window = sorted.get(i);
            shares.add(new MonthShare(window.windowStart(), window.windowEnd(), amounts[i]));
        }
        return shares;
    }

    // Floors total * weight[i] / sum(weight), then gives the leftover 1-by-1 to the largest remainders; a tie keeps the
    // order weights[] already came in (callers sort by the tie-break key first), because List.sort is stable.
    private static long[] largestRemainderSplit(long total, long[] weights) {
        long sumWeight = 0;
        for (long weight : weights) {
            sumWeight += weight;
        }
        if (sumWeight == 0) {
            if (total == 0) {
                return new long[weights.length];
            }
            throw new IllegalArgumentException("Cannot split " + total + " VND over a zero-weight window");
        }
        long[] base = new long[weights.length];
        long[] remainderNumerator = new long[weights.length];
        long allocated = 0;
        for (int i = 0; i < weights.length; i++) {
            long numerator = total * weights[i];
            base[i] = Math.floorDiv(numerator, sumWeight);
            remainderNumerator[i] = numerator - base[i] * sumWeight;
            allocated += base[i];
        }
        long leftover = total - allocated;
        List<Integer> byRemainderDesc = IntStream.range(0, weights.length).boxed()
                .sorted((a, b) -> Long.compare(remainderNumerator[b], remainderNumerator[a])).toList();
        for (int k = 0; k < leftover; k++) {
            base[byRemainderDesc.get(k)] += 1;
        }
        return base;
    }

    /** A route's trip weight for one window, as {@link vn.unipass.service.RideQuery} supplies it, resolved to a weight. */
    public record RouteWeight(int routeId, long weightMilli) {
    }

    /** One route's share of a window's price. */
    public record RouteShare(int routeId, long amountVnd) {
    }

    /** One calendar month a ticket's validity touches, with the number of effective days in it. */
    public record MonthWindow(LocalDate windowStart, LocalDate windowEnd, int dayCount) {
    }

    /** One window's share of a ticket's price. */
    public record MonthShare(LocalDate windowStart, LocalDate windowEnd, long amountVnd) {
    }
}
