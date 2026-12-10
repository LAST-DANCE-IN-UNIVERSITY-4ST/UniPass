package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** The totals of one route in an operator statement: boardings (a_i), distance (b_i) and money. Source: UNI-99-ui SPECS §1C.2, Q11. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementRouteTotalResponse {

    @Schema(description = "Route ID. Empty for the group of lines that carry no route.", example = "1")
    Integer routeId;

    @Schema(description = "Route code.", example = "DEMO-BUS-01")
    String routeCode;

    @Schema(description = "Route name.", example = "Tuyến buýt đối soát")
    String routeName;

    @Schema(description = "Total boardings of the route (a_i). 0 when no line of the route carries boardings.", example = "20")
    Integer boardingsCount;

    @Schema(description = "Total distance of the route in metres (b_i), an integer. 0 when no line carries a distance.", example = "50000")
    Long totalDistanceM;

    @Schema(description = "Total distance in kilometres with 1 decimal place.", example = "50.0")
    Double totalDistanceKm;

    @Schema(description = "Money of the route, in VND, an integer: the single-ride, pass, free-card and Ring 1 lines added up.",
            example = "209924")
    Long amountVnd;
}
