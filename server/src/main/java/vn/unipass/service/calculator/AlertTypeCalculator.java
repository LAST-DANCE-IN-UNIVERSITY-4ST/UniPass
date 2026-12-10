package vn.unipass.service.calculator;

import java.util.List;
import java.util.Map;

/**
 * Picks the AlertType (one of the six allowed by tblFraudAlert's CHECK) from the strongest reason of a score. Speed gives
 * IMPOSSIBLE_TRAVEL, several devices or overlapping rides or expired QR give PASS_SHARING, repeated refused tap-ins give DUPLICATE_TAP,
 * anything else VELOCITY; no reason gives PASS_SHARING. Source: docs/database/10-ai.md §4.3; .vibe/UNI-97/SPECS.md Q29 (a); PLAN D10.
 */
public final class AlertTypeCalculator {

    private AlertTypeCalculator() {
    }

    /** The alert type for the reasons, most extreme first. */
    public static String alertType(List<Map<String, Object>> reasons) {
        if (reasons == null || reasons.isEmpty()) {
            return "PASS_SHARING";
        }
        String feature = String.valueOf(reasons.get(0).get("feature"));
        return switch (feature) {
            case "max_implied_speed_kmh" -> "IMPOSSIBLE_TRAVEL";
            case "distinct_devices_10m_max", "overlapping_open_rides", "qr_expired_attempts_24h" -> "PASS_SHARING";
            case "duplicate_tap_attempts_24h" -> "DUPLICATE_TAP";
            default -> "VELOCITY";
        };
    }
}
