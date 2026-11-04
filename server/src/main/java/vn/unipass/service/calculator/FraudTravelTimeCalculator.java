package vn.unipass.service.calculator;

import java.time.Duration;
import java.time.OffsetDateTime;

/** Impossible travel: elapsed time shorter than configured minimum. Source: srs-10b UP-AI-03; UNI-100 Q1 a. */
public final class FraudTravelTimeCalculator {

    private FraudTravelTimeCalculator() {}

    public static boolean isImpossibleTravel(OffsetDateTime earlier, OffsetDateTime later, int minTravelSeconds) {
        if (minTravelSeconds <= 0) {
            return false;
        }
        long seconds = Duration.between(earlier, later).getSeconds();
        return seconds >= 0 && seconds < minTravelSeconds;
    }
}
