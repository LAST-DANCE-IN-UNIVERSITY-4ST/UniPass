package vn.unipass.domain.clearing;

import java.time.LocalDate;
import java.util.List;

/**
 * Usage behind one SINGLE_RIDE line: the rides, metres, route and riders of one organization, route and business date, counted
 * over the same rides that make up the line's fare. {@code distanceM} is the sum the rides recorded (0 when they recorded 0 m),
 * null only when no ride recorded a distance. {@code passengerNames} are at most three rider names in the order of each rider's
 * first ride, one entry per person; {@code passengerCount} counts every rider of the group, a ride with no passenger counting
 * as one guest. For display only, never for money. Source: UNI-84 SPECS B6, B9, B10, Q3, Q5, Q9, Q10, Q11, Q13;
 * 08-revenue-clearing.md §4.9 (Q83).
 */
public record SingleRideUsage(int organizationId, int routeId, LocalDate businessDate, int ridesCount, Long distanceM,
        String routeCode, String routeName, List<String> passengerNames, int passengerCount) {

    public SingleRideUsage {
        passengerNames = passengerNames == null ? List.of() : List.copyOf(passengerNames);
    }
}
