package vn.unipass.service.calculator;

import java.time.LocalDate;

/**
 * Ring-1 bus waiver window 01/07/2026–30/06/2027; tourist buses excluded; the whole trip must lie inside Ring 1 (UNI-90 R1 b).
 * Source: NQ 68/2026/NQ-HĐND Điều 8 khoản 1; docs/database/00-danh-gia-va-pham-vi.md §1; UP-RIDE-07; srs-07.
 */
public final class Ring1WaiverCalculator {

    private static final LocalDate WAIVER_FROM = LocalDate.of(2026, 7, 1);
    private static final LocalDate WAIVER_TO = LocalDate.of(2027, 6, 30);

    private Ring1WaiverCalculator() {}

    public static boolean isRing1WaiverDay(LocalDate businessDate) {
        return !businessDate.isBefore(WAIVER_FROM) && !businessDate.isAfter(WAIVER_TO);
    }

    /**
     * Five conditions of NQ 68/2026 Điều 8 khoản 1: subsidised bus route, the whole trip inside Ring 1 (boarding and alighting stop
     * both RING1), waiver day, not tourist. Tourist = RouteKind BUS_TOURIST. A rider who never alights has no alighting stop and
     * is not waived. Source: .vibe/UNI-90/SPECS.md R1 (b), R3; docs/database/van-ban-can-cu.md rows 8 and 8b.
     */
    public static boolean qualifiesForRing1Waiver(
            boolean routeSubsidized, String originZoneCode, String destinationZoneCode, LocalDate businessDate, boolean touristRoute) {
        return routeSubsidized
                && "RING1".equals(originZoneCode)
                && "RING1".equals(destinationZoneCode)
                && isRing1WaiverDay(businessDate)
                && !touristRoute;
    }
}
