package vn.unipass.dto.request.wallet;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import vn.unipass.enums.TransportMode;

/**
 * Boarding electronic bus or metro: hold the fare through the end of the route. onDate (the day the fare rule applies) may be
 * empty and then means today in Vietnam. Source: srs-05 UP-WAL-05; UNI-27 Q1; UNI-100 R1.
 */
public record HoldFareCommand(UUID transitAccountId, long rideId, LocalDate rideBusinessDate, int routeVariantId,
        int boardingSeqNo, LocalDate onDate, TransportMode transportMode) {

    public HoldFareCommand(UUID transitAccountId, long rideId, LocalDate rideBusinessDate, int routeVariantId,
            int boardingSeqNo, LocalDate onDate) {
        this(transitAccountId, rideId, rideBusinessDate, routeVariantId, boardingSeqNo, onDate, TransportMode.BUS);
    }

    public HoldFareCommand {
        Objects.requireNonNull(transitAccountId, "transitAccountId");
        Objects.requireNonNull(rideBusinessDate, "rideBusinessDate");
        if (transportMode == null) {
            transportMode = TransportMode.BUS;
        }
    }
}
