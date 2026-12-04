package vn.unipass.dto.request.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** Body of POST /ai-models/journey-ranking/train: LOGIT is the only algorithm. Source: .vibe/UNI-91 SPECS 1.54, Q64. */
@Schema(description = "Which dataset to train the LOGIT model on, optionally which days of it, how to split it, how long the fit may run and where it starts and how hard it is pulled.")
public record TrainModelRequest(
        @NotBlank @Schema(description = "Id of a dataset from the list.", example = "real") String datasetId,
        @Schema(description = "First day of the range, Vietnam time, inclusive. Empty: from the first query.", example = "2026-12-01")
        LocalDate fromDate,
        @Schema(description = "Last day of the range, Vietnam time, inclusive. Empty: to the last query.", example = "2026-12-31")
        LocalDate toDate,
        @Min(50) @Max(95) @Schema(description = "Share of the queries that fit the model, 50 to 95 (a slider on the screen); the rest evaluate it. Empty: 80.", example = "80")
        Integer trainPercent,
        @Min(10) @Max(100) @Schema(description = "Most Newton steps the fit may take, 10 to 100. Empty: 50.", example = "50")
        Integer maxIterations,
        @Size(min = 5, max = 5)
        @Schema(description = "Start and pull of the five common weights, in order in-vehicle minutes, wait minutes, walk minutes, transfers, fare per 1,000 VND; "
                + "each 0 to 10. Empty: the built-in start [0.05, 0.10, 0.10, 0.75, 0.19455].")
        List<@NotNull @DecimalMin("0") @DecimalMax("10") Double> initialBetas,
        @DecimalMin("0.1") @DecimalMax("1000") @Schema(description = "How hard the five common weights are pulled to the start, 0.1 to 1000. Empty: 30.", example = "30")
        Double l2Common,
        @DecimalMin("0.1") @DecimalMax("100") @Schema(description = "How hard the weights of each entitlement type are pulled to zero, 0.1 to 100. Empty: 2.", example = "2")
        Double l2Entitlement,
        @Size(max = 80) @Schema(description = "Display name of the new version, at most 80 characters, unique among versions. Empty: \"Phiên bản N\".", example = "Bản tháng 12")
        String versionName) {
}
