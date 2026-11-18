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
@Schema(description = "A station on a published metro line, without the departure board")
public class MetroStationSummaryResponse {

    @Schema(example = "thuong-dinh")
    String stationSlug;

    @Schema(example = "Thượng Đình")
    String stationName;

    @Schema(example = "5")
    Integer sortOrder;

    @Schema(example = "05:30")
    String hoursStart;

    @Schema(example = "22:00")
    String hoursEnd;

    @Schema(example = "10 phút/chuyến")
    String frequencyText;
}
