package vn.unipass.service.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** Alert threshold from review capacity: tau = 1 - k / N. Source: .vibe/UNI-97/SPECS.md Q9, Q27 (b). */
public final class AlertThresholdCalculator {

    private static final int SCALE = 6;

    private AlertThresholdCalculator() {
    }

    /** Threshold in [0, 1] so that about k of the N scored cards are above it; k at or above N gives 0 (every card). Source: SPECS Q27 (b). */
    public static BigDecimal tau(int alertsPerRun, int scoredCards) {
        if (scoredCards <= 0 || alertsPerRun < 0) {
            throw new AppException(ErrorCode.AI_GUARD_INVALID_BATCH);
        }
        if (alertsPerRun >= scoredCards) {
            return BigDecimal.ZERO.setScale(SCALE);
        }
        BigDecimal share = BigDecimal.valueOf(alertsPerRun).divide(BigDecimal.valueOf(scoredCards), 12, RoundingMode.HALF_UP);
        return BigDecimal.ONE.subtract(share).setScale(SCALE, RoundingMode.HALF_UP);
    }
}
