package vn.unipass.dto.request.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of PATCH /ai-models/journey-ranking/datasets/{id}: only the name changes. Source: .vibe/UNI-91 SPECS 1.47, Q81. */
@Schema(description = "New name of a dataset.")
public record RenameDatasetRequest(
        @NotBlank @Size(max = 80) @Schema(description = "Dataset name, at most 80 characters, unique among datasets.", example = "Tháng 12") String name) {
}
