package vn.unipass.dto.response.fraud;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** One alert with the rides that are its evidence. Source: docs/database/10-ai.md §4.3, §4.4. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlertDetailResponse {

    UUID fraudAlertId;
    Integer modelId;
    String alertType;
    String severity;
    BigDecimal riskScore;
    UUID fareMediumId;
    UUID transitAccountId;
    UUID passengerId;
    @Schema(description = "JSON explanation: reasons, features, threshold, model version.")
    String explanation;
    String status;
    UUID reviewedBy;
    OffsetDateTime reviewedAt;
    String resolutionAction;
    OffsetDateTime createdAt;
    @Schema(description = "Transport mode of the alert: 1 BUS, 2 METRO; null for an old alert with no evidence ride.")
    Short modeId;
    @Schema(description = "Operator organization that handles the alert; null means only the REGULATOR sees it.")
    Integer organizationId;
    @Schema(description = "Evidence rides of this alert.")
    List<EvidenceRide> rides;

    /** One evidence ride: id, business date, role (PRIMARY, EVIDENCE, CONTEXT). */
    public record EvidenceRide(Long rideId, java.time.LocalDate rideBusinessDate, String roleInAlert) {
    }
}
