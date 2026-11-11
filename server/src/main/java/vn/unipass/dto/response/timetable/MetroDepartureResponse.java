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
@Schema(description = "One published train departure at a station")
public class MetroDepartureResponse {

    @Schema(example = "outbound")
    String directionCode;

    @Schema(example = "05:38")
    String departTime;

    @Schema(example = "Cát Linh")
    String originName;

    @Schema(example = "Yên Nghĩa")
    String destName;

    @Schema(example = "5")
    Integer sortOrder;
}
