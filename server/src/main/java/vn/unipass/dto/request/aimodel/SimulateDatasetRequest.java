package vn.unipass.dto.request.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** Body of POST /ai-models/journey-ranking/datasets/simulate. Source: .vibe/UNI-91 SPECS 1.38. */
@Schema(description = "A new simulated dataset drawn from the real candidates.")
public record SimulateDatasetRequest(
        @Size(max = 80) @Schema(description = "Name shown in the list; may be empty.", example = "Thử 200 truy vấn") String name,
        @NotNull @Min(2) @Schema(description = "Queries to draw; at most the number of real candidate sets available.", example = "200")
        Integer nQueries,
        @NotNull @Schema(description = "Percent of STUDENT, OFFICE, PASS and SENIOR; they must add up to 100.",
                example = "{\"STUDENT\":40,\"OFFICE\":20,\"PASS\":20,\"SENIOR\":20}") Map<String, Double> shares,
        @Schema(description = "Seed; the same seed gives the same dataset.", example = "42") Integer seed) {
}
