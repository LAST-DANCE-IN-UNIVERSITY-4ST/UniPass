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
@Schema(description = "One seeded AFC device")
public class AfcDeviceResponse {

    @Schema(description = "Device id", example = "1")
    Integer deviceId;

    @Schema(description = "Device serial", example = "BUS-VAL-DEMO-01")
    String deviceSerial;

    @Schema(description = "Device type", example = "BUS_VALIDATOR")
    String deviceType;

    @Schema(description = "Owning organization id", example = "4")
    Integer organizationId;

    @Schema(description = "Stop id when fixed at a stop", example = "1")
    Integer stopId;

    @Schema(description = "Vehicle id when the reader is bolted to a bus; null for a gate at a stop", example = "12")
    Integer vehicleId;

    @Schema(description = "BOARDING or ALIGHTING for a bus door reader; null for a gate", example = "BOARDING")
    String doorRole;

    @Schema(description = "Label of the vehicle (a demo label, not a real plate); null for a gate", example = "Xe 01-01")
    String vehiclePlate;

    @Schema(description = "ACTIVE / FAULTY / RETIRED", example = "ACTIVE")
    String status;
}
