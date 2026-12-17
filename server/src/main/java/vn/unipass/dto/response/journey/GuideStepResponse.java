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
@Schema(description = "One step of the guide. The screen writes the sentence in the user's language from the code and these numbers.")
public class GuideStepResponse {

    @Schema(description = "Kind of step.", example = "WALK_TO_STOP",
            allowableValues = {"WALK_TO_STOP", "RIDE_BUS", "RIDE_METRO", "TAP_OUT_REMINDER", "TRANSFER_WALK", "WALK_TO_DESTINATION"})
    String code;

    @Schema(description = "Metres of the leg. 0 when the step has no distance.", example = "220")
    int distanceM;

    @Schema(description = "Estimated minutes of the leg. 0 when the step has no time.", example = "3")
    int minutes;

    @Schema(description = "Stops passed on a ride. 0 for other steps.", example = "6")
    int stopCount;

    @Schema(description = "Route code on a ride or tap-out reminder. Empty otherwise.", example = "BUS_04")
    String routeCode;

    @Schema(description = "Name of the stop the step starts at. Empty when not used.", example = "Hà Đông")
    String fromName;

    @Schema(description = "Name of the stop the step ends at. Empty when not used.", example = "Nguyễn Trãi")
    String toName;
}
