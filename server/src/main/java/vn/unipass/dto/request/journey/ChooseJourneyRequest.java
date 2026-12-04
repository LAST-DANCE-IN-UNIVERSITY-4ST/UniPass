package vn.unipass.dto.request.journey;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /journeys/queries/{queryId}/choice: the journey the passenger opened. Source: .vibe/UNI-91 SPECS 1.49, 1.52. */
@Schema(description = "The journey the passenger opened, with the signed result of the search it came from.")
public record ChooseJourneyRequest(
        @NotBlank @Size(max = 20000) @Schema(description = "resultToken returned by POST /journeys/recommend.") String resultToken,
        @NotNull @Min(1) @Max(5) @Schema(description = "Number of the journey the passenger opened (its rank in the list, 1 to 5).",
                example = "2") Integer candidateNo) {
}
