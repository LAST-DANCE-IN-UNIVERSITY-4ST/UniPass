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
@Schema(description = "Transit route catalog row")
public class RouteResponse {

    @Schema(description = "Route primary key", example = "1")
    Integer routeId;

    @Schema(description = "Stable route code", example = "METRO_2A", requiredMode = Schema.RequiredMode.REQUIRED)
    String routeCode;

    @Schema(description = "Display name", example = "Cat Linh – Ha Dong")
    String routeName;

    @Schema(description = "1 = BUS, 2 = METRO", example = "2")
    Short modeId;

    @Schema(description = "Operating organization id (snapshot source for rides)", example = "5")
    Integer organizationId;

    @Schema(description = "Organization code", example = "METRO_HN")
    String organizationCode;

    @Schema(description = "Subsidized bus routes qualify for Ring-1 free boarding", example = "true")
    Boolean isSubsidized;

    @Schema(description = "ACTIVE | SUSPENDED | CLOSED", example = "ACTIVE")
    String status;
}
