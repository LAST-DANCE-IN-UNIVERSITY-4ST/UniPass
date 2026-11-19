package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Map;

/**
 * Card of one version of the journey-ranking model: algorithm, dataset, weights or importance, and the held-out numbers of
 * four rankers. Numbers are model statistics, never money. Source: .vibe/UNI-91 SPECS 1.30, 1.40, 1.41.
 */
@Schema(description = "Card of one version of the journey-ranking model. The labels of simulated datasets are not observed behaviour.")
public record JourneyModelCardResponse(
        @Schema(description = "Id of the version, e.g. v003-random-forest.", example = "v001-logit") String versionId,
        @Schema(example = "1") int versionNo,
        @Schema(example = "JOURNEY_RANK_MNL") String modelCode,
        @Schema(example = "v1") String modelVersion,
        @Schema(description = "LOGIT, DECISION_TREE, RANDOM_FOREST or GRADIENT_BOOSTING.", example = "LOGIT") String algorithm,
        @Schema(example = "builtin") String datasetId,
        String datasetName,
        @Schema(description = "Display name set by an administrator, empty when none.") String label,
        @Schema(description = "A note set by an administrator, empty when none.") String description,
        @Schema(description = "When the version was trained, ISO-8601.") String trainedAt,
        @Schema(description = "SIMULATED_ON_REAL_NETWORK: real candidates, simulated choices. UPLOADED: data sent by an administrator.",
                example = "SIMULATED_ON_REAL_NETWORK") String dataSource,
        @Schema(description = "Queries with two or more candidates in the dataset.", example = "792") int nQueries,
        @Schema(description = "Queries used to fit the model (80 percent).", example = "633") int nTrain,
        @Schema(description = "Held-out queries used for the numbers below (20 percent).", example = "159") int nTest,
        @Schema(description = "Queries per passenger group.") Map<String, Integer> groupCounts,
        @Schema(description = "False when the dataset has fewer queries than the minimum (300).") boolean enoughData,
        @Schema(description = "A warning to show next to the numbers, empty when there is none.") String warning,
        @Schema(description = "True only for LOGIT: the other algorithms give no factor split on /journey.") boolean contribAvailable,
        @Schema(description = "LOGIT only: learned weight per minute on the vehicle, waiting, walking, per transfer and per 1,000 VND.")
        Map<String, Double> betas,
        @Schema(description = "LOGIT only: each weight in minutes on the vehicle, e.g. transferInVehicleMin = one transfer costs that many minutes.")
        Map<String, Double> betaMeaning,
        @Schema(description = "Tree algorithms only: how much each feature matters, adding up to 1.") Map<String, Double> importance,
        @Schema(description = "Mean log-probability the model gives to the chosen candidate on held-out queries.")
        double testMeanLogLikelihood,
        @Schema(description = "Top-1, MRR and NDCG@3 of alwaysFastest, alwaysCheapest, handWeights and learnedModel on held-out queries.")
        Map<String, RankerMetrics> metrics,
        @Schema(description = "The same four rankers when the hidden weights of one factor group move by 30 percent. Empty for uploaded data.")
        Map<String, Map<String, RankerMetrics>> sensitivity,
        @Schema(description = "Plain statement of what the numbers do and do not show.") String note,
        @Schema(description = "True for the version that answers /journeys/rank now.") boolean active) {

    /** Hit rate of rank 1, mean reciprocal rank and NDCG@3 of one ranker. */
    public record RankerMetrics(double top1, double mrr, double ndcg3) {
    }
}
