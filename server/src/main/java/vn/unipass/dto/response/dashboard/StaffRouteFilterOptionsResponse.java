package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Distinct column filter values for GET /dashboard/routes.")
public record StaffRouteFilterOptionsResponse(
        List<String> modeCodes,
        List<String> routeCodes,
        List<String> routeNames,
        @Schema(description = "tblRide.BusinessDate values yyyy-MM-DD with completed or inferred rides.") List<String> businessDates) {
}