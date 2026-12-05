package vn.unipass.domain.ride;

import java.time.LocalDate;
import java.util.List;

/** Column filters on the staff routes table (dashboard tab Tuyến và ga). */
public record StaffRouteColumnFilter(
        List<String> modeCodes,
        List<String> routeCodes,
        List<String> routeNames,
        LocalDate businessDateFrom,
        LocalDate businessDateTo,
        List<LocalDate> businessDates) {

    public static StaffRouteColumnFilter empty() {
        return new StaffRouteColumnFilter(List.of(), List.of(), List.of(), null, null, List.of());
    }
}