package vn.unipass.dto.request.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of POST /ai-models/journey-ranking/train. Source: .vibe/UNI-91 SPECS 1.40. */
@Schema(description = "Which dataset to train on and with which algorithm.")
public record TrainModelRequest(
        @NotBlank @Schema(description = "Id of a dataset from the list.", example = "builtin") String datasetId,
        @NotBlank @Pattern(regexp = "LOGIT|DECISION_TREE|RANDOM_FOREST|GRADIENT_BOOSTING")
        @Schema(description = "LOGIT, DECISION_TREE, RANDOM_FOREST or GRADIENT_BOOSTING.", example = "RANDOM_FOREST") String algorithm) {
}
