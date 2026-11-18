package vn.unipass.dto.request.wallet;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Alighting an electronic bus: give back the part of the hold that the real fare did not use. fareRuleId is the rule the hold
 * returned, so a price change in between does not matter. waiveWhole gives back the whole hold: the trip lay entirely inside Ring 1
 * (NQ 68/2026 Điều 8 khoản 1, UNI-90 R1 b). Source: srs-05 UP-WAL-06; UNI-27 Q1, Q6.
 */
public record ReleaseFareCommand(long rideId, LocalDate rideBusinessDate, int routeVariantId, int boardingSeqNo,
        int alightingSeqNo, int fareRuleId, boolean waiveWhole) {

    public ReleaseFareCommand {
        Objects.requireNonNull(rideBusinessDate, "rideBusinessDate");
    }

    /** The usual release: the surplus of the hold over the real fare. */
    public ReleaseFareCommand(long rideId, LocalDate rideBusinessDate, int routeVariantId, int boardingSeqNo, int alightingSeqNo,
            int fareRuleId) {
        this(rideId, rideBusinessDate, routeVariantId, boardingSeqNo, alightingSeqNo, fareRuleId, false);
    }
}
