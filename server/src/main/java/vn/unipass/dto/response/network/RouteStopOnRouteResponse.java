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
@Schema(description = "One stop on a route variant in travel order (demo gate diagram)")
public class RouteStopOnRouteResponse {

    @Schema(description = "Sequence on the variant (1-based travel order)", example = "1")
    Short seqNo;

    @Schema(description = "Stop id", example = "10")
    Integer stopId;

    @Schema(description = "Stop code", example = "METRO_G01")
    String stopCode;

    @Schema(description = "Display name", example = "Metro ga 1")
    String stopName;

    @Schema(description = "RING1 or OUTSIDE", example = "OUTSIDE")
    String zoneCode;

    @Schema(description = "Metres from variant origin to this stop", example = "700")
    Integer cumulativeDistanceM;

    @Schema(description = "Metres from previous stop to this stop (0 at origin)", example = "700")
    Integer segmentDistanceM;

    @Schema(description = "WGS84 latitude", example = "21.04")
    Double latitude;

    @Schema(description = "WGS84 longitude", example = "105.84")
    Double longitude;

    @Schema(description = "Terminal stop on this variant", example = "false")
    Boolean terminal;
}
