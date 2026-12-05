package vn.unipass.dto.response.dashboard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Distinct values for multi-select column filters on GET /dashboard/exceptions, within the dashboard period filter only. */
@Schema(description = "Distinct column filter values for the exceptions table.")
public record StaffExceptionFilterOptionsResponse(
        @Schema(description = "Exception kinds present in the list.") List<String> kinds,
        @Schema(description = "Route codes present in the exception list.") List<String> routeCodes,
        @Schema(description = "Stop names present in the exception list.") List<String> stopNames,
        @Schema(description = "Detail texts present in the exception list.") List<String> details,
        @Schema(description = "Business dates (yyyy-MM-dd, Vietnam) of occurredAt.") List<String> businessDates) {
}