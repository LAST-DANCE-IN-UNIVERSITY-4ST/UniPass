package vn.unipass.dto.response.network;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Ordered stops on the demo route variant for gate diagram")
public class RouteStopSequenceResponse {

    @Schema(description = "Route id", example = "2")
    Integer routeId;

    @Schema(description = "Route code", example = "METRO_2A")
    String routeCode;

    @Schema(description = "Route display name", example = "Metro 2A Cát Linh–Yên Nghĩa")
    String routeName;

    @Schema(description = "Variant id used (first variant on route in demo)", example = "3")
    Integer routeVariantId;

    @Schema(description = "Variant direction code", example = "OUT")
    String directionCode;

    @Schema(description = "Stops in SeqNo order")
    List<RouteStopOnRouteResponse> stops;
}
