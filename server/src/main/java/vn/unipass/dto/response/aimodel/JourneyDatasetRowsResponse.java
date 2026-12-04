package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** One page of the journey rows of a dataset, in a form a person can read. Source: .vibe/UNI-91 SPECS 1.53. */
@Schema(description = "One page of the journey rows of a dataset.")
public record JourneyDatasetRowsResponse(
        @Schema(description = "The rows of this page, newest query first.") List<Row> items,
        @Schema(description = "Zero-based page number.", example = "0") int page,
        @Schema(description = "Rows per page.", example = "20") int size,
        @Schema(description = "All rows of the dataset inside the date range.", example = "1692") long total) {

    /** One journey of a query: when it was searched, the entitlement codes, minutes, transfers, fare as the server computed itand whether it was chosen. */
    public record Row(String queryId, OffsetDateTime searchedAt, List<String> entitlements, String priority, int candidateNo,
                      int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd, Double probability, boolean chosen) {
    }
}
