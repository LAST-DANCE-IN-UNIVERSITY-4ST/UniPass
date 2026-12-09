package vn.unipass.domain.journey;

import java.util.List;

/**
 * How one training run is configured: the split, the step limit, the start of the five common weights and how hard the weights are
 * pulled. A null start or pull means the AI service uses its built-in value. Source: .vibe/UNI-91 SPECS 1.61, 1.63.
 */
public record TrainOptions(int trainPercent, int maxIterations, List<Double> initialBetas, Double l2Common, Double l2Entitlement) {

    /** The split and the step limit only, everything else built in. */
    public static TrainOptions of(int trainPercent, int maxIterations) {
        return new TrainOptions(trainPercent, maxIterations, null, null, null);
    }
}
