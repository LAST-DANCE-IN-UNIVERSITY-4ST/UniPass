package vn.unipass.domain.journey;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/** The card the AI service returns after training, stored as CardJson of a model version. Numbers are statistics, never money. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ModelCardBody(String algorithm, String modelCode, String dataSource, int nQueries, int nTrain, int nTest,
                            Map<String, Integer> entitlementCounts, boolean enoughData, String warning, boolean contribAvailable,
                            Map<String, Double> betas, Map<String, Map<String, Double>> deltas, Map<String, Double> betaMeaning,
                            double testMeanLogLikelihood, Map<String, Metrics> metrics,
                            Map<String, Map<String, Metrics>> sensitivity, String note, Config config,
                            List<Point> convergence, int iterations, boolean converged, long fitMillis) {

    /** The split, the step limit, the start of the common weights and the two pulls the run used (the last three are empty on older versions). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Config(int trainPercent, int testPercent, int maxIterations, int seed, List<Double> initialBetas, Double l2Common,
                         Double l2Entitlement) {
    }

    /** One Newton step of the fit: mean log-likelihood of the training and held-out queries, and the largest weight change. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Point(int iteration, double trainLogLikelihood, Double testLogLikelihood, double maxStep) {
    }

    /** Top-1, MRR and NDCG@3 of one ranker on held-out queries. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metrics(double top1, double mrr, double ndcg3) {
    }
}
