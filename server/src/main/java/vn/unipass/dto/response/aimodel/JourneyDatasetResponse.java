package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.Map;

/** Card of a dataset a model can be trained on. Source: .vibe/UNI-91 SPECS 1.53, 1.56. */
@Schema(description = "Card of a journey-query dataset.")
public record JourneyDatasetResponse(
        @Schema(description = "Id: 'real' for the real data, 'builtin' for the base set of the image, otherwise made by the system.",
                example = "real") String datasetId,
        String name,
        @Schema(description = "BUILT_IN, REAL, SIMULATED or UPLOADED.", example = "REAL") String source,
        @Schema(description = "True for the base set that ships in the AI image: it cannot be edited or deleted.") boolean builtIn,
        @Schema(description = "Queries with two or more journeys and a chosen one.", example = "792") int nQueries,
        @Schema(description = "Journey rows.", example = "1692") int nRows,
        @Schema(description = "Queries per entitlement code (EntitlementCode of tblEntitlementType).") Map<String, Integer> entitlementCounts,
        @Schema(description = "False when the dataset has fewer queries than the minimum (300).") boolean enoughData,
        @Schema(description = "Seed of the simulation, empty for other sources.") Integer seed,
        @Schema(description = "When the dataset was created.") OffsetDateTime createdAt,
        String note) {
}
