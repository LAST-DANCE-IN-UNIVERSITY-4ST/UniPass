package vn.unipass.wallet;

import vn.unipass.service.RecommendationScoringClient;

/**
 * Fake of the FastAPI scorer for UNI-37 tests: no network, no FastAPI container needed. Default answers 0.5, the
 * same neutral value {@link vn.unipass.service.impl.HttpRecommendationScoringClient} falls back to when the real
 * service is unreachable — so a test that leaves this unconfigured already exercises the "AI is down" outcome.
 */
public class FakeRecommendationScoringClient implements RecommendationScoringClient {

    private volatile double probability = 0.5;

    public void stub(double probability) {
        this.probability = probability;
    }

    @Override
    public double predictAcceptanceProbability(long estimatedSavingVnd, int ridesCount) {
        return probability;
    }
}
