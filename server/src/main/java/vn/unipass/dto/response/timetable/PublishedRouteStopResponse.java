package vn.unipass.dto.response.timetable;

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
@Schema(description = "One stop of a published bus direction, for the map. Not a fare stop.")
public class PublishedRouteStopResponse {

    @Schema(description = "A leaves terminal A. B leaves terminal B.", example = "A")
    String directionCode;

    @Schema(example = "Bến xe Gia Lâm")
    String stopName;

    @Schema(example = "1")
    Integer sortOrder;

    @Schema(example = "21.048541")
    Double latitude;

    @Schema(example = "105.878978")
    Double longitude;
}
