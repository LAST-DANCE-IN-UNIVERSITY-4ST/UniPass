package vn.unipass.dto.response.guard;

import java.math.BigDecimal;

/** Result of one batch scoring run. Source: SPECS Q16, Q27 (b), Q35. */
public record ScoringRunResponse(
        String modelVersion,
        int scoredCards,
        BigDecimal threshold,
        int alertsRaised,
        int randomSamples,
        boolean shadowScored) {
}
