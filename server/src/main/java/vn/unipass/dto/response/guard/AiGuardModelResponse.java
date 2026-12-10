package vn.unipass.dto.response.guard;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

/** One AI Guard version as the admin screen shows it. Source: docs/database/10-ai.md §4.1; V52. */
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AiGuardModelResponse {

    @Schema(description = "Registry id.")
    Integer modelId;
    @Schema(description = "Model code: FRAUD_GUARD_BUS or FRAUD_GUARD_METRO (the old FRAUD_GUARD before the split by mode).")
    String modelCode;
    @Schema(description = "BUS or METRO; null for the old FRAUD_GUARD.")
    String mode;
    @Schema(description = "Version id on the AI service, for example g001-iforest.")
    String modelVersion;
    @Schema(description = "ISOLATION_FOREST or RANDOM_FOREST.")
    String algorithm;
    @Schema(description = "SHADOW, ACTIVE or RETIRED.")
    String status;
    @Schema(description = "TRAIN or RETRAIN.")
    String trainType;
    @Schema(description = "Registry id of the parent version of a RETRAIN.")
    Integer parentModelId;
    @Schema(description = "Account that trained it.")
    UUID trainedBy;
    @Schema(description = "Account that approved (promoted) it.")
    UUID approvedBy;
    OffsetDateTime approvedAt;
    OffsetDateTime activatedAt;
    OffsetDateTime retiredAt;
    @Schema(description = "PERCENTILE (a rank among reference cards) or PROBABILITY (not calibrated).")
    String scoreType;
    @Schema(description = "Score threshold for a PROBABILITY model; null for a PERCENTILE model (computed per run as 1 - k / N).")
    BigDecimal threshold;
    String artifactSha256;
    @Schema(description = "Metrics card JSON of the version (test-part numbers, baselines, importance).")
    String metrics;
    OffsetDateTime createdAt;
}
