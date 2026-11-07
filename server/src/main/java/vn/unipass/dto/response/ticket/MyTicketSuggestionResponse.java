package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.RiderClass;

/** What the passenger sees after opening Gợi ý vé. Amounts are the rule result; the screen does not recompute them. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MyTicketSuggestionResponse {

    @Schema(description = "True when a time-pass is strictly cheaper than paying per ride and a recommendation row was stored.")
    boolean suggested;

    @Schema(description = "Cheapest product over the 30-day window.", example = "MULTI_MONTH")
    String recommendedProductCode;

    @Schema(description = "Price class quoted for that product.", example = "STANDARD")
    RiderClass recommendedRiderClass;

    @Schema(description = "Single-ride cost of completed rides in the window, VND.", example = "14100")
    long baselineCostVnd;

    @Schema(description = "Cheapest product price scaled to 30 days, VND.", example = "500000")
    long cheapestScaledVnd;

    @Schema(description = "baselineCostVnd minus cheapestScaledVnd, floored at 0.", example = "0")
    long estimatedSavingVnd;

    @Schema(description = "Completed rides in the window. Zero when an already stored suggestion is returned.")
    int ridesCount;

    @Schema(description = "Last moment a stored suggestion is shown. Absent when nothing was stored.")
    OffsetDateTime validUntil;

    @Schema(description = "When a stored suggestion was generated. Absent when nothing was stored.")
    OffsetDateTime generatedAt;
}
