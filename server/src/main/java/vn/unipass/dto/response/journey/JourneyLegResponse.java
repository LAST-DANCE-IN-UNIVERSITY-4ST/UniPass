package vn.unipass.dto.response.journey;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.JourneyLegMode;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "One leg of a journey: a walk, a bus ride or a metro ride")
public class JourneyLegResponse {

    @Schema(description = "WALK, BUS (BRT is a bus) or METRO.", example = "METRO")
    JourneyLegMode mode;

    @Schema(description = "Route code. Empty for a walk.", example = "METRO_2A")
    String routeCode;

    @Schema(description = "Route name. Empty for a walk.", example = "Metro 2A Cát Linh–Yên Nghĩa")
    String routeName;

    @Schema(description = "Name of the start. For an access walk this is empty (the passenger's own point).", example = "Ga 1")
    String fromName;

    @Schema(description = "Name of the end. For an egress walk this is empty (the passenger's own point).", example = "Ga 12")
    String toName;

    @Schema(description = "Start latitude in degrees, for the map.", example = "21.0285")
    double fromLatitude;

    @Schema(description = "Start longitude in degrees, for the map.", example = "105.8542")
    double fromLongitude;

    @Schema(description = "End latitude in degrees, for the map.", example = "21.0245")
    double toLatitude;

    @Schema(description = "End longitude in degrees, for the map.", example = "105.8412")
    double toLongitude;

    @Schema(description = "Metres of the leg, an integer.", example = "12500")
    int distanceM;

    @Schema(description = "Estimated minutes on the leg (walking or riding), an integer.", example = "21")
    int minutes;

    @Schema(description = "Estimated wait at the boarding stop before a ride, in minutes. 0 for a walk.", example = "3")
    int waitMinutes;

    @Schema(description = "Stops passed on a ride. 0 for a walk.", example = "11")
    int stopCount;

    @Schema(description = "VND the rider pays for a ride, an integer; 0 when Ring 1 waives it or a pass covers it. Absent for a walk.",
            example = "18625")
    Long fareVnd;

    @Schema(description = "VND the fare formula gives for the ride, an integer, before any waiver or pass. Absent for a walk.",
            example = "18625")
    Long standardFareVnd;

    @Schema(description = "True when the Ring 1 waiver makes this ride free.", example = "false")
    boolean waivedRing1;

    @Schema(description = "True when the rider's time pass covers this ride.", example = "false")
    boolean coveredByPass;

    @Schema(description = "True for a walk longer than the far-walk limit (500 m).", example = "false")
    boolean farWalk;

    @Schema(description = "Stops passed on a ride, from boarding to alighting, in order. Empty for a walk.")
    List<LegStopResponse> stops;

    @Schema(description = "Name of the last stop of the route direction, which tells the rider which vehicle to board. Empty for a walk.",
            example = "Yên Nghĩa")
    String towards;
}
