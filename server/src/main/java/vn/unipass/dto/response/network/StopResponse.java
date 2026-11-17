package vn.unipass.dto.response.network;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "One seeded stop or station")
public class StopResponse {

    @Schema(description = "Stop id", example = "1")
    Integer stopId;

    @Schema(description = "Stable stop code", example = "BUS_S01")
    String stopCode;

    @Schema(description = "Display name", example = "Điểm lên buýt demo")
    String stopName;

    @Schema(description = "Stop kind", example = "BUS_STOP")
    String stopKind;

    @Schema(description = "RING1 or OUTSIDE", example = "OUTSIDE")
    String zoneCode;

    @Schema(description = "ACTIVE / …", example = "ACTIVE")
    String status;

    @Schema(description = "Latitude in degrees, six decimals. Used to find stops near a point (UNI-91).", example = "21.028169")
    Double latitude;

    @Schema(description = "Longitude in degrees, six decimals. Used to find stops near a point (UNI-91).", example = "105.827364")
    Double longitude;
}
