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
@Schema(description = "One published departure from a terminal. Not an arrival time at an intermediate stop.")
public class TerminalDepartureResponse {

    @Schema(description = "A is the first terminal of the route, B is the other terminal", example = "A")
    String directionCode;

    @Schema(example = "BX Gia Lâm")
    String terminalName;

    @Schema(description = "Vehicle duty number printed on the board", example = "1")
    Integer vehicleNo;

    @Schema(example = "05:00")
    String departTime;

    @Schema(example = "1")
    Integer sortOrder;
}
