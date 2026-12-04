package vn.unipass.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import vn.unipass.domain.guard.GuardMode;

/**
 * UniPass Guard tuning read from .env, no default (UNI-97). Every number is a demo value chosen by the operator:
 * SPECS Q8 (high score), Q9 (the two costs, shadow days, minimum labels, Recall and Precision@k minimums, group ratio), Q57 and Q71 (k of each
 * team), Q60 and Q73 (card rule: 5 refused taps in 15 minutes or 10 in 60), Q5 and Q32 (speed ceilings), Q35 (random samples), Q42 (duplicate
 * tap seconds), Q12 and Q57 (simulation size per mode and seed).
 */
@ConfigurationProperties(prefix = "unipass.guard")
public record AiGuardProperties(
        int alertsPerRunBus,
        int alertsPerRunMetro,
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
        int cardRuleFailShort,
        int cardRuleShortMinutes,
        int cardRuleFailLong,
        int cardRuleLongMinutes,
        int simNormalCards,
        int simFraudCards,
        long simSeed) {

    /** k of one team: the most alerts a scoring run may raise for that mode (Q57, Q71). */
    public int alertsPerRun(GuardMode mode) {
        return mode == GuardMode.METRO ? alertsPerRunMetro : alertsPerRunBus;
    }
}
