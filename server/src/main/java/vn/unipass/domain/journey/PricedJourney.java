package vn.unipass.domain.journey;

import java.util.List;
import java.util.Map;
import vn.unipass.service.calculator.journey.GuideStep;

/** A ranked, priced journey ready to map to the response. Source: .vibe/UNI-91/SPECS.md §1.5–1.14, §1.20. */
public record PricedJourney(int rank, boolean recommended, int totalMinutes, int transfers, long totalFareVnd,
                            long standardFareVnd, int totalDistanceM, int walkMetres, boolean farWalk,
                            boolean insufficientBalance, List<PricedLeg> legs, List<GuideStep> guide,
                            JourneyComparison comparison, Map<String, Double> contrib,
                            Double choiceProbability) {
}
