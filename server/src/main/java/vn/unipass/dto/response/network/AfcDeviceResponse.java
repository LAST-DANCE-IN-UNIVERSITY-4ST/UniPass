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
@Schema(description = "AFC device catalog row")
public class AfcDeviceResponse {

    @Schema(description = "Device primary key", example = "1")
    Integer deviceId;

    @Schema(description = "Device serial used at tap ingest", example = "GATE-M2A-01", requiredMode = Schema.RequiredMode.REQUIRED)
    String deviceSerial;

    @Schema(description = "GATE | VALIDATOR | BUS_VALIDATOR", example = "GATE")
    String deviceType;

    @Schema(description = "Owning organization id", example = "5")
    Integer organizationId;

    @Schema(description = "Owning organization code", example = "METRO_HN")
    String organizationCode;

    @Schema(description = "Host stop id when fixed at a gate", example = "1")
    Integer stopId;

    @Schema(description = "Host stop code", example = "M2A_01")
    String stopCode;

    @Schema(description = "ACTIVE | FAULTY | RETIRED", example = "ACTIVE")
    String status;
}
