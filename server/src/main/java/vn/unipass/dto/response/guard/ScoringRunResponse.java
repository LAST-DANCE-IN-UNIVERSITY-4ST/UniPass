package vn.unipass.dto.response.guard;

import java.math.BigDecimal;

/**
 * Result of one part of a batch scoring run: BUS model, METRO model, the cross-mode rule or the card rule. For a rule part,
 * {@code modelVersion} is the rule's version, {@code scoredCards} the cards it checked and the threshold is 0. Source: SPECS Q16, Q27 (b), Q35, Q55, Q57, Q60.
 */
public record ScoringRunResponse(
        String part,
        String modelVersion,
        int scoredCards,
        BigDecimal threshold,
        int alertsRaised,
        int randomSamples,
        boolean shadowScored) {
}
