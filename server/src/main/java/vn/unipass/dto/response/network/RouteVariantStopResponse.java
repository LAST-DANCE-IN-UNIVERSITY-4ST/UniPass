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
@Schema(description = "Ordered stop on a route variant with cumulative distance")
public class RouteVariantStopResponse {

    @Schema(description = "Sequence along the variant", example = "1")
    Short seqNo;

    @Schema(description = "Stop id", example = "1")
    Integer stopId;

    @Schema(description = "Stop code", example = "M2A_01")
    String stopCode;

    @Schema(description = "Stop name", example = "Cat Linh")
    String stopName;

    @Schema(description = "Cumulative distance from the first stop, in metres, an integer", example = "0")
    Integer cumulativeDistanceM;

    @Schema(description = "RING1 or OUTSIDE", example = "RING1")
    String zoneCode;
}
