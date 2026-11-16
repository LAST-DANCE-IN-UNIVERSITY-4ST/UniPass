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
@Schema(description = "A resolved journey start or end")
public class JourneyEndpointResponse {

    @Schema(description = "Name shown to the passenger: a stop, a place, or the coordinate text.", example = "Hồ Gươm")
    String label;

    @Schema(description = "Latitude the search used, in degrees.", example = "21.028511")
    double latitude;

    @Schema(description = "Longitude the search used, in degrees.", example = "105.852")
    double longitude;
}
