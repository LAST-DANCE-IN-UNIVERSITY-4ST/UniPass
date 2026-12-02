package vn.unipass.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * UniPass Guard tuning read from .env, no default (UNI-97). Every number is a demo value chosen by the operator:
 * SPECS Q8 (high score), Q9 (k, the two costs, shadow days, minimum labels, Recall and Precision@k minimums, group ratio), Q5 and Q32 (speed ceilings),
 * Q35 (random samples), Q42 (duplicate tap seconds), Q12 (simulation size and seed).
 */
@ConfigurationProperties(prefix = "unipass.guard")
public record AiGuardProperties(
        int alertsPerRun,
        int costFn,
        int costFp,
        BigDecimal highScore,
        int randomSamplesPerRun,
        int shadowMinDays,
        int minNewLabels,
        BigDecimal recallMin,
        BigDecimal precisionAtKMin,
        BigDecimal groupRatioMax,
        int busCeilingKmh,
        int metroCeilingKmh,
        int duplicateTapSeconds,
        int simNormalCards,
        int simFraudCards,
        long simSeed) {
}
