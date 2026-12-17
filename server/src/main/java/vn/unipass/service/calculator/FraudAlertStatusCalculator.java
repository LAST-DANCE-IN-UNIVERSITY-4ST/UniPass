package vn.unipass.service.calculator;

import java.util.Map;
import java.util.Set;

/** Which status moves of a fraud alert are allowed (SPECS Q41 a): NEW to any other; UNDER_REVIEW to a final status; a final status never changes. */
public final class FraudAlertStatusCalculator {

    private static final Set<String> FINAL = Set.of("CONFIRMED", "FALSE_POSITIVE", "DISMISSED");
    private static final Map<String, Set<String>> ALLOWED = Map.of(
            "NEW", Set.of("UNDER_REVIEW", "CONFIRMED", "FALSE_POSITIVE", "DISMISSED"),
            "UNDER_REVIEW", FINAL);

    private FraudAlertStatusCalculator() {
    }

    /** True when an alert in {@code from} may move to {@code to}. Source: SPECS Q41 (a). */
    public static boolean canMove(String from, String to) {
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    /** True for CONFIRMED, FALSE_POSITIVE and DISMISSED. */
    public static boolean isFinal(String status) {
        return FINAL.contains(status);
    }
}
