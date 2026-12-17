package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/** One ride of the staff journey list, and its detail (UNI-89 SPECS 4.11). The passenger is shown masked. */
@Schema(description = "One ride for staff. The passenger code is masked.")
public record StaffJourneyResponse(
        long rideId,
        LocalDate businessDate,
        @Schema(description = "Masked passenger code, e.g. 'UP-••••1A2B'; null when the ride has no passenger.") String passengerMask,
        @Schema(description = "BUS or METRO.") String mode,
        String routeCode,
        String routeName,
        String originStopName,
        String destinationStopName,
        OffsetDateTime boardedAt,
        OffsetDateTime alightedAt,
        @Schema(description = "Minutes between boarding and alighting; null while the ride is open.") Long durationMinutes,
        @Schema(description = "Fare recorded for the ride, in VND; null while not yet charged.") Long fareAmountVnd,
        @Schema(description = "STORED_VALUE, TIME_PASS, SINGLE_TICKET, FREE_ENTITLEMENT or UNPAID.") String coverageType,
        @Schema(description = "COMPLETED, IN_PROGRESS, OVERDUE, INFERRED or OTHER.") String journeyStatus) {

    /** The detail of one ride: the row, the fare in three numbers, and the taps that made it. */
    public record Detail(
            StaffJourneyResponse journey,
            @Schema(description = "Amount held from the wallet when boarding, in VND; null when nothing was held.") Long heldAmountVnd,
            @Schema(description = "Amount given back on alighting, in VND; null when nothing was given back.") Long releasedAmountVnd,
            @Schema(description = "Distance of the ride in metres; null when unknown.") Integer distanceM,
            List<TapRow> taps) {
    }

    /** One tap of the ride. */
    public record TapRow(
            String source,
            long tapEventId,
            @Schema(description = "IN or OUT.") String tapType,
            OffsetDateTime tappedAt,
            String resultCode,
            String denyReason,
            @Schema(description = "True when the device was offline and sent the tap later.") boolean offline,
            String stopName,
            String deviceSerial) {
    }
}
