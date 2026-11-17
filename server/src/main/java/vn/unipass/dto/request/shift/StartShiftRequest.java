package vn.unipass.dto.request.shift;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** The driver's shift login on the bus reader. Source: docs/database/02-organization-network.md §4.10; UNI-90 U1. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StartShiftRequest {

    @Schema(description = "Id of the vehicle whose reader the driver logs in on", example = "1")
    @NotNull
    @Min(1)
    Integer vehicleId;

    @Schema(description = "Route variant (route and direction) the vehicle is about to run", example = "7")
    @NotNull
    @Min(1)
    Integer routeVariantId;

    @Schema(description = "Published terminal departure the driver picks, HH:mm", example = "08:00", type = "string", pattern = "^\\d{2}:\\d{2}$")
    @NotNull
    LocalTime departTime;
}
