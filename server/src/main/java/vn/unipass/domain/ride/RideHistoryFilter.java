package vn.unipass.domain.ride;

import java.time.OffsetDateTime;
import vn.unipass.enums.TransportMode;

/**
 * Optional filters of the passenger's ride history; a null field means no filter. {@code query} is already trimmed and
 * length-checked by the service. Source: UNI-80 Q8, PLAN G3.
 *
 * @param from  rides boarded at or after this instant
 * @param to    rides boarded at or before this instant
 * @param mode  METRO keeps metro rides; BUS keeps every other mode (the same two-way read as the ride mapper)
 * @param query text found in the route code, route name, boarding stop name or alighting stop name, any letter case
 * @param routeId only rides on this route (UNI-89: the statistics screen lists the rides of the route it filters on)
 */
public record RideHistoryFilter(OffsetDateTime from, OffsetDateTime to, TransportMode mode, String query, Integer routeId) {

    /** No filter at all. */
    public static RideHistoryFilter none() {
        return new RideHistoryFilter(null, null, null, null, null);
    }
}
