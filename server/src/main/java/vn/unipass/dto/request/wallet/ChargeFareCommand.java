package vn.unipass.dto.request.wallet;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Entering a metro gate when the fare is already known: charge it once, for two stations of one route variant (srs-02 UP-NET-06).
 * onDate may be empty and then means today in Vietnam. Source: srs-05 UP-WAL-07; UNI-27 Q1, Q8.
 */
public record ChargeFareCommand(UUID transitAccountId, long rideId, LocalDate rideBusinessDate, int routeVariantId,
        int fromSeqNo, int toSeqNo, LocalDate onDate) {

    public ChargeFareCommand {
        Objects.requireNonNull(transitAccountId, "transitAccountId");
        Objects.requireNonNull(rideBusinessDate, "rideBusinessDate");
    }
}
