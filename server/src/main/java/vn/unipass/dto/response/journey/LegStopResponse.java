package vn.unipass.dto.response.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "A stop a ride passes, for drawing the route on a map")
public class LegStopResponse {

    @Schema(description = "Stop name.", example = "Văn Quán")
    String name;

    @Schema(description = "Latitude in degrees.", example = "20.977742")
    double latitude;

    @Schema(description = "Longitude in degrees.", example = "105.784762")
    double longitude;
}
