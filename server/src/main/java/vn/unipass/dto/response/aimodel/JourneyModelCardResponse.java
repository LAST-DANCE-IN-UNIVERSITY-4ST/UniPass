package vn.unipass.dto.response.aimodel;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Card of one version of the journey-ranking model: dataset and date range trained on, weights (common and per entitlement) and the
 * held-out numbers of four rankers. Numbers are model statistics, never money. Source: .vibe/UNI-91 SPECS 1.54, 1.55, 1.56.
 */
@Schema(description = "Card of one version of the journey-ranking model. The labels of simulated datasets are not observed behaviour.")
public record JourneyModelCardResponse(
        @Schema(description = "Id of the version, e.g. v003-logit.", example = "v003-logit") String versionId,
        @Schema(example = "3") int versionNo,
        @Schema(example = "JOURNEY_RANK_MNL") String modelCode,
        @Schema(example = "v3") String modelVersion,
        @Schema(description = "Always LOGIT.", example = "LOGIT") String algorithm,
        @Schema(description = "Dataset trained on; empty when that dataset was deleted afterwards.", example = "real") String datasetId,
        @Schema(description = "Name of the dataset at training time.") String datasetName,
        @Schema(description = "First day of the range trained on, Vietnam time; empty when none.") LocalDate fromDate,
        @Schema(description = "Last day of the range trained on, Vietnam time; empty when none.") LocalDate toDate,
        @Schema(description = "Display name; an administrator can change it.") String label,
        @Schema(description = "A note an administrator wrote, empty when none.") String description,
        @Schema(description = "When the version was trained.") OffsetDateTime trainedAt,
        @Schema(description = "SIMULATED_ON_REAL_NETWORK: real candidates, simulated choices. REAL: what passengers opened. UPLOADED: data sent by an administrator.",
                example = "REAL") String dataSource,
        @Schema(description = "Queries in the training data.", example = "792") int nQueries,
        @Schema(description = "Queries used to fit the model (70, 80 or 90 percent, see config).", example = "633") int nTrain,
        @Schema(description = "Held-out queries used for the numbers below (the rest, see config).", example = "159") int nTest,
        @Schema(description = "Queries per entitlement code in the training data.") Map<String, Integer> entitlementCounts,
        @Schema(description = "False when the training data has fewer queries than the minimum (300).") boolean enoughData,
        @Schema(description = "A warning to show next to the numbers, empty when there is none.") String warning,
        @Schema(description = "Learned weight per minute on the vehicle, waiting, walking, per transfer and per 1,000 VND.")
        Map<String, Double> betas,
        @Schema(description = "Extra weight of waiting, walking and transfers for each entitlement code that had enough queries.")
        Map<String, Map<String, Double>> deltas,
        @Schema(description = "Each weight in minutes on the vehicle, e.g. transferInVehicleMin = one transfer costs that many minutes.")
        Map<String, Double> betaMeaning,
        @Schema(description = "Mean log-probability the model gives to the chosen journey on held-out queries.")
        double testMeanLogLikelihood,
        @Schema(description = "Top-1, MRR and NDCG@3 of alwaysFastest, alwaysCheapest, handWeights and learnedModel on held-out queries.")
        Map<String, RankerMetrics> metrics,
        @Schema(description = "The same four rankers when the hidden weights of one factor group move by 30 percent. Empty for data that is not simulated.")
        Map<String, Map<String, RankerMetrics>> sensitivity,
        @Schema(description = "Plain statement of what the numbers do and do not show.") String note,
        @Schema(description = "Split and step limit the run used; empty for the base version.") TrainConfig config,
        @Schema(description = "Mean log-likelihood after each Newton step on the training and held-out queries; empty for the base version.")
        List<ConvergencePoint> convergence,
        @Schema(description = "Newton steps the fit took.", example = "7") int iterations,
        @Schema(description = "True when the last step changed no weight.") boolean converged,
        @Schema(description = "Milliseconds the fit took.", example = "203") long fitMillis,
        @Schema(description = "True for the version that ranks journeys now.") boolean active,
        @Schema(description = "True for the base version of the AI image: it cannot be edited or deleted.") boolean builtIn) {

    /** Share of queries that fit the model and share that evaluate it, and the most Newton steps allowed. */
    public record TrainConfig(int trainPercent, int testPercent, int maxIterations, int seed,
                              @Schema(description = "Start and pull of the five common weights; empty on older versions.") List<Double> initialBetas,
                              @Schema(description = "How hard the common weights were pulled to the start; empty on older versions.") Double l2Common,
                              @Schema(description = "How hard the per-entitlement weights were pulled to zero; empty on older versions.") Double l2Entitlement) {
    }

    /** One point of the convergence curve. */
    public record ConvergencePoint(int iteration, double trainLogLikelihood, Double testLogLikelihood, double maxStep) {
    }

    /** Hit rate of rank 1, mean reciprocal rank and NDCG@3 of one ranker. */
    public record RankerMetrics(double top1, double mrr, double ndcg3) {
    }
}
