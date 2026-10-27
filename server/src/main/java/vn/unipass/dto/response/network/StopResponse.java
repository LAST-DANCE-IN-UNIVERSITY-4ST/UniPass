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
@Schema(description = "Stop or station catalog row")
public class StopResponse {

    @Schema(description = "Stop primary key", example = "1")
    Integer stopId;

    @Schema(description = "Stable stop code", example = "M2A_01", requiredMode = Schema.RequiredMode.REQUIRED)
    String stopCode;

    @Schema(description = "Display name", example = "Cat Linh")
    String stopName;

    @Schema(description = "RING1 or OUTSIDE", example = "RING1", requiredMode = Schema.RequiredMode.REQUIRED)
    String zoneCode;

    @Schema(description = "ACTIVE or CLOSED", example = "ACTIVE")
    String status;
}
