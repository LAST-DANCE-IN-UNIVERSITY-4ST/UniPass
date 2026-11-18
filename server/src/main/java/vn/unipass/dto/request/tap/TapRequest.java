package vn.unipass.dto.request.tap;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** Gate tap payload. Source: docs/specs/architecture/02-cong-nghe-va-demo.md §4; UNI-100. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TapRequest {

    @NotNull
    @Min(1)
    Integer deviceId;

    @NotNull
    @Min(0)
    Long deviceSeq;

    @NotBlank
    String qrCode;

    /** Required for a gate at a stop; a bus reader leaves it out and the route comes from the vehicle's shift (UNI-90 U4). */
    @Min(1)
    Integer routeId;

    /** Required for a gate at a stop; a bus reader leaves it out and the stop comes from its GPS fix (UNI-90 U2, U4). */
    @Min(1)
    Integer stopId;

    /** GPS fix of an on-vehicle reader, in degrees. Both or none. Source: UNI-90 U2, U4. */
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    Double lat;

    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    Double lng;

    /** BOARD = tap-in, ALIGHT = tap-out (matches frontend GateDirection). */
    @NotBlank
    String direction;

    /** Optional vehicle direction (OUT = outbound, IN = return). Omitted on bidirectional station gates. */
    String routeDirection;

    OffsetDateTime tappedAt;
}
