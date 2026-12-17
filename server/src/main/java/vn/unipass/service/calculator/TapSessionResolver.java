package vn.unipass.service.calculator;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Decides what a tap-in means when the card already has an OPEN ride: the same trip tapped again (replay: same ride, no new hold, no
 * new charge) or a forgotten tap-out (close the old ride, open a new one). Pure rules, no database.
 * A bus reader knows the trip (the vehicle's shift), so the same shift is the same trip at any stop. A metro or BRT gate needs the
 * same route, the same station and the same scheduled departure; where no schedule applies, the same station inside the minutes
 * window. Source: .vibe/UNI-90/SPECS.md Q3, Q4, Q5, Q7, T3.
 */
public final class TapSessionResolver {

    /** What the tap-in is. */
    public enum Decision { REPLAY, CLOSE_AND_OPEN }

    private TapSessionResolver() {}

    /**
     * REPLAY when the new tap-in belongs to the open ride, otherwise CLOSE_AND_OPEN.
     * newTripKey is empty when no schedule applies to the new tap (BRT, metro outside published hours).
     */
    public static Decision decideTapIn(int openRouteId, Integer openOriginStopId, String openTripKey, OffsetDateTime openBoardedAt,
            int newRouteId, int newStopId, boolean vehicleReader, Optional<String> newTripKey, OffsetDateTime tappedAt, int windowMinutes) {
        if (openRouteId != newRouteId) {
            return Decision.CLOSE_AND_OPEN;
        }
        if (newTripKey.isPresent()) {
            boolean sameTrip = newTripKey.get().equals(openTripKey);
            boolean sameStation = vehicleReader || (openOriginStopId != null && openOriginStopId == newStopId);
            return sameTrip && sameStation ? Decision.REPLAY : Decision.CLOSE_AND_OPEN;
        }
        boolean sameStation = openOriginStopId != null && openOriginStopId == newStopId;
        boolean unscheduled = openTripKey == null;
        return sameStation && unscheduled && TripKeyCalculator.isSameTripWindow(openBoardedAt, tappedAt, windowMinutes)
                ? Decision.REPLAY : Decision.CLOSE_AND_OPEN;
    }
}
