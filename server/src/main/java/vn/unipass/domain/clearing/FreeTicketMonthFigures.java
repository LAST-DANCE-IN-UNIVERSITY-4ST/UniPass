package vn.unipass.domain.clearing;

/**
 * The figures of one month of free-ticket revenue: the inputs and the result, all whole numbers, so the month can be rebuilt
 * (08 §1 "không tái lập"). {@code valuePerTicketVnd} is DT_free; {@code totalVnd} = DT_free × freePersons.
 * Source: QĐ 3316 mục 3.3; UNI-99 SPECS Q4–Q8, Q15; docs/database/08-revenue-clearing.md §4.5.
 */
public record FreeTicketMonthFigures(long totalDistanceFreeM, int freePersons, long totalDistanceMonthPassM, int monthPassPersons,
        long priorityPriceVnd, long avgDistanceFreeM, long avgDistanceMonthPassM, long valuePerTicketVnd, long totalVnd) {
}
