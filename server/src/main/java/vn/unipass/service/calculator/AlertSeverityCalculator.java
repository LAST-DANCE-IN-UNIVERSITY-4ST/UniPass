package vn.unipass.service.calculator;

import java.math.BigDecimal;
import java.util.Optional;

/** Severity of an alert from its score: none below tau, MEDIUM from tau, HIGH from the high score. Source: SPECS Q8, Q29 (a). */
public final class AlertSeverityCalculator {

    public static final String MEDIUM = "MEDIUM";
    public static final String HIGH = "HIGH";

    private AlertSeverityCalculator() {
    }

    /** Empty when the score is below tau (no alert); HIGH at or above the high score; otherwise MEDIUM. Source: SPECS Q8. */
    public static Optional<String> severity(BigDecimal score, BigDecimal tau, BigDecimal highScore) {
        if (score.compareTo(tau) < 0) {
            return Optional.empty();
        }
        return Optional.of(score.compareTo(highScore) >= 0 ? HIGH : MEDIUM);
    }
}
