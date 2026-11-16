package vn.unipass.domain.journey;

import java.util.List;
import vn.unipass.enums.JourneyLegMode;

/**
 * One priced leg of a journey. For a walk the fare fields are null (a walk has no fare) and the stop list is empty; for a ride
 * the fare is the amount the rider pays (0 when Ring 1 waived or a pass covers it), the standard fare is what the fare formula
 * gives, the stops are those passed from boarding to alighting, and the towards name is the last stop of the route direction
 * (which vehicle to board). A walk has an empty towards name.
 * Source: .vibe/UNI-91/SPECS.md §1.5–1.9, §1.20, Q12, Q18.
 */
public record PricedLeg(JourneyLegMode mode, String routeCode, String routeName, String fromName, String toName,
                        double fromLatitude, double fromLongitude, double toLatitude, double toLongitude, int distanceM,
                        int minutes, int waitMinutes, int stopCount, Long fareVnd, Long standardFareVnd,
                        boolean waivedRing1, boolean coveredByPass, boolean farWalk, List<PricedLegStop> stops,
                        String towardsName) {
}
