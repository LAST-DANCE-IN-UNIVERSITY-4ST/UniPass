package vn.unipass.service;

import java.util.List;
import java.util.Map;
import vn.unipass.dto.request.guard.GuardConfigRequest;
import vn.unipass.dto.request.guard.GuardRowRequest;
import vn.unipass.dto.response.guard.GuardScoreRemoteResponse;

/**
 * Asks the FastAPI AI Guard to score, train and retrain. It sends and reads only feature numbers, never a money table
 * (UP-AI-04, ADR-0003). A card is opaque JSON here because Spring Boot stores it in tblAiModelRegistry.Metrics as it is.
 */
public interface GuardScoringClient {

    /** Scores the rows with one named version; the registry's hash is checked by the AI service before the file is loaded. */
    GuardScoreRemoteResponse score(String versionId, String expectedSha256, List<GuardRowRequest> rows);

    /** Trains a new version from scratch and returns its card; it never activates a version. */
    Map<String, Object> train(String algorithm, List<GuardRowRequest> rows, GuardConfigRequest config, long seed);

    /** Learns again from a parent version on new rows and returns the new card (with metrics against the parent). */
    Map<String, Object> retrain(String parentVersionId, List<GuardRowRequest> rows, long seed);

    /** The stage and percent of the training running now on the AI service (idle when none). */
    Map<String, Object> trainProgress();
}
