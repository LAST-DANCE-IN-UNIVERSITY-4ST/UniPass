package vn.unipass.domain.ride;

import java.time.LocalDate;
import java.util.List;

/**
 * The filter shared by every staff analytics call: business days, mode (null = every mode the staff member may see),
 * routes, stops, optional AFC devices. UNI-89 SPECS 4.11.
 *
 * @param modeId    1 = BUS, 2 = METRO, null = both
 * @param routeIds  only these routes; empty = every route
 * @param stopIds   only rides or taps at these stops; empty = every stop
 * @param deviceIds only taps on these AFC devices; empty = every device (tap list)
 */
public record StaffAnalyticsFilter(
        LocalDate from, LocalDate to, Short modeId, List<Integer> routeIds, List<Integer> stopIds, List<Integer> deviceIds) {

    /** The same filter for another period (the period before). */
    public StaffAnalyticsFilter withPeriod(LocalDate newFrom, LocalDate newTo) {
        return new StaffAnalyticsFilter(newFrom, newTo, modeId, routeIds, stopIds, deviceIds);
    }
}
