package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;

/** One tap of the staff tap list (UNI-89 SPECS 4.11). */
@Schema(description = "One tap event for staff.")
public record StaffTapEventResponse(
        @Schema(description = "EVENT for an accepted tap (tblTapEvent), ATTEMPT for a refused one (tblTapAttempt). The id is unique inside one source.") String source,
        long tapEventId,
        @Schema(description = "IN or OUT.") String tapType,
        OffsetDateTime tappedAt,
        @Schema(description = "ALLOW or the reason code of the refusal.") String resultCode,
        String denyReason,
        @Schema(description = "True when the device was offline and sent the tap later.") boolean offline,
        String routeCode,
        String stopName,
        String deviceSerial) {
}
