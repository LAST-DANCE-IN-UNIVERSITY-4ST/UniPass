package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementRouteItemResponse {

    @Schema(description = "Route ID.", example = "1")
    Integer routeId;

    @Schema(description = "Route code.", example = "DEMO-BUS-01")
    String routeCode;

    @Schema(description = "Route name.", example = "Tuyến buýt đối soát")
    String routeName;

    @Schema(description = "Transport mode ID (1: Bus, 2: Metro).", example = "1")
    Short modeId;

    @Schema(description = "Transport mode name.", example = "Bus")
    String modeName;

    @Schema(description = "Total boardings count (a_i).", example = "20")
    Integer boardingsCount;

    @Schema(description = "Total distance in metres (b_i), an integer.", example = "50000")
    Long totalDistanceM;

    @Schema(description = "Total distance in kilometres, formatted as a decimal with 1 decimal place.", example = "50.0")
    Double totalDistanceKm;

    @Schema(description = "Allocated amount for this route, in VND, an integer.", example = "209924")
    Long amountVnd;
}

