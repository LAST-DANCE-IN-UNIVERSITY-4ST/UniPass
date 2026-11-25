package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** One page of the candidate rows of a dataset, in a form a person can read. Source: .vibe/UNI-91 SPECS 1.37. */
@Schema(description = "One page of the candidate rows of a journey-choice dataset.")
public record JourneyDatasetRowsResponse(
        @Schema(description = "The rows of this page, in file order.") List<Row> items,
        @Schema(description = "Zero-based page number.", example = "0") int page,
        @Schema(description = "Rows per page.", example = "20") int size,
        @Schema(description = "All candidate rows in the dataset.", example = "1692") long total) {

    /** One candidate of a query: its minutes, transfers, fare as the server computed it, and whether the passenger chose it. */
    public record Row(String queryId, String group, int inVehicleMin, int waitMin, int walkMin, int transfers, long fareVnd,
                      boolean chosen) {
    }
}
