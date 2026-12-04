package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;

/** Where the training run is: its steps one by one, so the admin screen can show the process. Source: .vibe/UNI-91 SPECS 1.60. */
@Schema(description = "State of the latest training run: IDLE when none ran since the server started, RUNNING, DONE or FAILED.")
public record TrainingProgressResponse(
        @Schema(description = "IDLE, RUNNING, DONE or FAILED.", example = "RUNNING") String status,
        @Schema(description = "The steps in order: LOAD_DATA (read the rows), TRAIN (split, fit, evaluate in the AI service), SAVE (store the version).")
        List<Step> steps,
        @Schema(description = "The saved version when the run is DONE.", example = "v003-logit") String versionId,
        @Schema(description = "Why the run stopped when it is FAILED.") String message,
        @Schema(description = "Share of the queries used to fit, from the request.", example = "80") Integer trainPercent,
        @Schema(description = "Most Newton steps the fit may take, from the request.", example = "50") Integer maxIterations,
        @Schema(description = "When the run started.") OffsetDateTime startedAt,
        @Schema(description = "When the run ended; empty while RUNNING.") OffsetDateTime finishedAt) {

    /** One step: PENDING, RUNNING, DONE or FAILED, and the milliseconds it took or has taken so far. */
    public record Step(@Schema(example = "TRAIN") String key, @Schema(example = "DONE") String state,
                       @Schema(description = "Milliseconds; empty while PENDING.") Long millis) {
    }
}
