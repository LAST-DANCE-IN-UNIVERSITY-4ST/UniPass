package vn.unipass.service.calculator;

import java.time.LocalDate;

/** Ring-1 bus waiver window 01/07/2026–30/06/2027. Source: docs/database/00-danh-gia-va-pham-vi.md §1; UP-RIDE-07. */
public final class Ring1WaiverCalculator {

    private static final LocalDate WAIVER_FROM = LocalDate.of(2026, 7, 1);
    private static final LocalDate WAIVER_TO = LocalDate.of(2027, 6, 30);

    private Ring1WaiverCalculator() {}

    public static boolean isRing1WaiverDay(LocalDate businessDate) {
        return !businessDate.isBefore(WAIVER_FROM) && !businessDate.isAfter(WAIVER_TO);
    }

    public static boolean qualifiesForRing1Waiver(
            boolean routeSubsidized, String zoneCode, LocalDate businessDate) {
        return routeSubsidized && "RING1".equals(zoneCode) && isRing1WaiverDay(businessDate);
    }
}
