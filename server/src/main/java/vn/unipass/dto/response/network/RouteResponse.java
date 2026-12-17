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
@Schema(description = "One seeded transit route")
public class RouteResponse {

    @Schema(description = "Route id", example = "1")
    Integer routeId;

    @Schema(description = "Stable route code", example = "BUS_01")
    String routeCode;

    @Schema(description = "Display name", example = "Buýt 01 Bến xe Gia Lâm–Bến xe Yên Nghĩa")
    String routeName;

    @Schema(description = "Transport mode id (1=BUS, 2=METRO)", example = "1")
    Short modeId;

    @Schema(description = "Route kind", example = "BUS_CITY")
    String routeKind;

    @Schema(description = "Whether the route is subsidized", example = "true")
    Boolean isSubsidized;

    @Schema(description = "ACTIVE / SUSPENDED / CLOSED", example = "ACTIVE")
    String status;
}
