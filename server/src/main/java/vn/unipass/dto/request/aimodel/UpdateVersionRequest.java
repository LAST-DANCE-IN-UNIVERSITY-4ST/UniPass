package vn.unipass.dto.request.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

/** Body of PATCH /ai-models/journey-ranking/versions/{id}: only the display name and the note change. Source: .vibe/UNI-91 SPECS 1.45. */
@Schema(description = "New display name and note of a model version.")
public record UpdateVersionRequest(
        @Size(max = 80) @Schema(description = "Display name; may be empty.", example = "Bản thử A") String label,
        @Size(max = 300) @Schema(description = "A note about the version; may be empty.") String description) {
}
