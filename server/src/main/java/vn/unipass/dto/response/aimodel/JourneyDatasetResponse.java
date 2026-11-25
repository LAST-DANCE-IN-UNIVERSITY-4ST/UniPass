package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/** Card of a dataset a model can be trained on. Source: .vibe/UNI-91 SPECS 1.36. */
@Schema(description = "Card of a journey-choice dataset.")
public record JourneyDatasetResponse(
        @Schema(description = "Id made by the system.", example = "builtin") String datasetId,
        String name,
        @Schema(description = "BUILT_IN, SIMULATED or UPLOADED.", example = "BUILT_IN") String source,
        @Schema(description = "Queries with two or more candidates.", example = "792") int nQueries,
        @Schema(description = "Candidate rows.", example = "1692") int nRows,
        @Schema(description = "Queries per passenger group.") Map<String, Integer> groupCounts,
        @Schema(description = "False when the dataset has fewer queries than the minimum (300).") boolean enoughData,
        @Schema(description = "Seed of the simulation, empty for uploaded data.") Integer seed,
        @Schema(description = "When the dataset was created, ISO-8601.") String createdAt,
        String note) {
}
