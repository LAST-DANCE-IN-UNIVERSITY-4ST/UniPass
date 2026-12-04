package vn.unipass.dto.response.fraud;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlertResponse {

    @Schema(description = "Alert id.")
    UUID fraudAlertId;
    @Schema(description = "Model that raised the alert.")
    Integer modelId;
    @Schema(description = "Alert type, e.g. IMPOSSIBLE_TRAVEL.")
    String alertType;
    @Schema(description = "Severity band.")
    String severity;
    @Schema(description = "Risk score 0–1.")
    BigDecimal riskScore;
    UUID fareMediumId;
    UUID transitAccountId;
    UUID passengerId;
    @Schema(description = "JSON explanation from the model.")
    String explanation;
    @Schema(description = "Workflow status.")
    String status;
    UUID reviewedBy;
    OffsetDateTime reviewedAt;
    @Schema(description = "What staff decided to do: NONE in this release (no card is blocked, srs-10b §1.5).")
    String resolutionAction;
    OffsetDateTime createdAt;
    @Schema(description = "Transport mode of the alert: 1 BUS, 2 METRO; null for an old alert with no evidence ride.")
    Short modeId;
    @Schema(description = "Operator organization that handles the alert; null means only the REGULATOR sees it.")
    Integer organizationId;
}
