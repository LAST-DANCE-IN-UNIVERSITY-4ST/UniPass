package vn.unipass.service.calculator;

import java.util.Comparator;
import java.util.Map;

/**
 * Pure rules for the ticket-recommendation job that are specific to it: scaling a candidate product's price to the
 * observation window, picking the cheapest one, and the saving. The single-ride cost formula is NOT repeated here —
 * it is {@link DtiAllocationCalculator#weightMilli} (one formula, one place; auto-review round 1 F1), and the final
 * milli-to-VND step is {@link FareCalculator#toVnd}. No Spring, no I/O.
 * Source: docs/database/10-ai.md §4.2; .vibe/UNI-37/SPECS.md §2.5, §2.5a.
 */
public final class TicketRecommendationCalculator {

    private TicketRecommendationCalculator() {}

    /** A candidate product's price, scaled to cover the whole observation window (§2.5a): priceVnd × ceil(observationDays / validityDays). */
    public static long scaledCandidateCostVnd(long priceVnd, int validityDays, int observationDays) {
        if (priceVnd < 0 || validityDays <= 0 || observationDays < 0) {
            throw new IllegalArgumentException("Scaling inputs must be positive");
        }
        long requiredCount = Math.ceilDiv(observationDays, validityDays);
        return Math.multiplyExact(priceVnd, requiredCount);
    }

    /** The cheapest scaled candidate, tie-broken by product code ascending for a stable pick. */
    public static Map.Entry<String, Long> cheapestCandidate(Map<String, Long> scaledCosts) {
        if (scaledCosts == null || scaledCosts.isEmpty()) {
            throw new IllegalArgumentException("At least one candidate is required");
        }
        return scaledCosts.entrySet().stream()
                .min(Comparator.comparing(Map.Entry<String, Long>::getValue).thenComparing(Map.Entry::getKey))
                .orElseThrow();
    }

    /** Baseline minus the cheapest candidate, floored at 0 (10-ai.md §4.2: "Baseline − price(recommended), floor 0"). */
    public static long estimatedSaving(long baselineVnd, long cheapestScaledPriceVnd) {
        return Math.max(0L, baselineVnd - cheapestScaledPriceVnd);
    }
}
