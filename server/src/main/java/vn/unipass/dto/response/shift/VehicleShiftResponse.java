package vn.unipass.dto.response.shift;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.Builder;

/** One shift of a vehicle, for the bus reader and the AFC screen. Source: UNI-90 U1, U5, Q1. */
@Builder
public record VehicleShiftResponse(
        @Schema(description = "Shift id; also the bus TripKey") Long shiftId,
        @Schema(description = "Trip key stored on the rides of this shift", example = "SHIFT:12") String tripKey,
        Integer vehicleId,
        @Schema(description = "Vehicle label, a demo label rather than a real plate", example = "Xe 01-01") String plateNo,
        Integer routeId,
        String routeCode,
        String routeName,
        Integer routeVariantId,
        String variantName,
        @Schema(description = "OUT or IN", example = "OUT") String directionCode,
        @Schema(description = "Scheduled departure of the trip, HH:mm", example = "08:00") String departTime,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        @Schema(description = "LOGOUT, AUTO_ENDED or TERMINAL; null while the shift runs") String endReason,
        @Schema(description = "True while the shift has not ended") boolean active) {
}
