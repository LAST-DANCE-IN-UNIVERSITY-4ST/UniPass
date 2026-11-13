package vn.unipass.dto.request.tap;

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

    @NotNull
    @Min(1)
    Integer routeId;

    @NotNull
    @Min(1)
    Integer stopId;

    /** BOARD = tap-in, ALIGHT = tap-out (matches frontend GateDirection). */
    @NotBlank
    String direction;

    /** Optional vehicle direction (OUT = outbound, IN = return). Omitted on bidirectional station gates. */
    String routeDirection;

    OffsetDateTime tappedAt;
}
