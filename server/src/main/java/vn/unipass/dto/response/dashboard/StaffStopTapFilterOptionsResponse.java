package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Filter values for stop tap trend modal.")
public record StaffStopTapFilterOptionsResponse(
        @Schema(description = "IN and/or OUT.") List<String> tapTypes,
        @Schema(description = "Business dates yyyy-MM-dd with taps at this stop.") List<String> businessDates) {
}