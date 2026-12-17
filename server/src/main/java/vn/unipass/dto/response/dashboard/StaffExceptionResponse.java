package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** One thing for staff to check: a refused tap, an overdue ride, a ride closed without tap-out, or a fraud alert (UNI-89 SPECS 4.11). Read only. */
@Schema(description = "One item for staff to check. Read only.")
public record StaffExceptionResponse(
        @Schema(description = "TAP_DENIED, RIDE_OVERDUE, RIDE_EXIT_INFERRED or FRAUD_ALERT.") String kind,
        OffsetDateTime occurredAt,
        @Schema(description = "Ride to open in the journey detail; null for a tap or alert without a ride.") Long rideId,
        String routeCode,
        String stopName,
        String deviceSerial,
        @Schema(description = "The reason of the refusal, or the type and severity of the alert.") String detail) {
}
