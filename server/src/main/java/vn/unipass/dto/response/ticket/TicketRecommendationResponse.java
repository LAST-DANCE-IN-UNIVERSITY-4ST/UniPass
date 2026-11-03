package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.RiderClass;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketRecommendationResponse {

    @Schema(description = "Id of the recommendation.")
    UUID recommendationId;
    @Schema(description = "Code of the recommended ticket product.", example = "MULTI_MONTH")
    String recommendedProductCode;
    @Schema(description = "Price class the recommended price was quoted at.", example = "STANDARD")
    RiderClass recommendedRiderClass;
    @Schema(description = "Rule-computed saving in VND if the passenger switches, never negative.", example = "439000")
    Long estimatedSavingVnd;
    @Schema(description = "Rule-computed cost in VND of the passenger's ride history if paid single-ride.", example = "939000")
    Long baselineCostVnd;
    @Schema(description = "Last moment this recommendation is shown.")
    OffsetDateTime validUntil;
    @Schema(description = "When this recommendation was generated.")
    OffsetDateTime generatedAt;
}
