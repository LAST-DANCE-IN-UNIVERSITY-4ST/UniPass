package vn.unipass.dto.request.wallet;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Boarding an electronic bus: hold the fare through the end of the route. onDate (the day the fare rule applies) may be empty
 * and then means today in Vietnam. Source: srs-05 UP-WAL-05; UNI-27 Q1.
 */
public record HoldFareCommand(UUID transitAccountId, long rideId, LocalDate rideBusinessDate, int routeVariantId,
        int boardingSeqNo, LocalDate onDate) {

    public HoldFareCommand {
        Objects.requireNonNull(transitAccountId, "transitAccountId");
        Objects.requireNonNull(rideBusinessDate, "rideBusinessDate");
    }
}
