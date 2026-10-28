package vn.unipass.dto.request.wallet;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Alighting an electronic bus: give back the part of the hold that the real fare did not use. fareRuleId is the rule the hold
 * returned, so a price change in between does not matter. Source: srs-05 UP-WAL-06; UNI-27 Q1, Q6.
 */
public record ReleaseFareCommand(long rideId, LocalDate rideBusinessDate, int routeVariantId, int boardingSeqNo,
        int alightingSeqNo, int fareRuleId) {

    public ReleaseFareCommand {
        Objects.requireNonNull(rideBusinessDate, "rideBusinessDate");
    }
}
