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
@Schema(description = "How the recommended journey differs from the next one; every number is the next journey minus the recommended one")
public class JourneyComparisonResponse {

    @Schema(description = "Minutes the recommended journey saves. Negative when it is slower.", example = "15")
    int minutesFaster;

    @Schema(description = "Fare difference in VND, an integer. Negative when the recommended journey costs more.", example = "-6000")
    long fareDifferenceVnd;

    @Schema(description = "Transfer difference. Negative when the recommended journey has more transfers.", example = "-1")
    int transfersDifference;
}
