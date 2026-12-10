package vn.unipass.domain.guard;

import java.util.List;

/**
 * The seven features sent to the AI service, in the fixed order the model was trained on (SPECS Q34 a). Keys are the snake_case names
 * the FastAPI side uses. Windows: 10 minutes for devices, 24 hours for the counts.
 */
public final class GuardFeatureNames {

    public static final String DISTINCT_DEVICES_10M_MAX = "distinct_devices_10m_max";
    public static final String MIN_INTER_TAP_SECONDS = "min_inter_tap_seconds";
    public static final String MAX_IMPLIED_SPEED_KMH = "max_implied_speed_kmh";
    public static final String OVERLAPPING_OPEN_RIDES = "overlapping_open_rides";
    public static final String QR_EXPIRED_ATTEMPTS_24H = "qr_expired_attempts_24h";
    public static final String DENY_ATTEMPTS_24H = "deny_attempts_24h";
    public static final String DUPLICATE_TAP_ATTEMPTS_24H = "duplicate_tap_attempts_24h";

    public static final List<String> ORDER = List.of(
            DISTINCT_DEVICES_10M_MAX,
            MIN_INTER_TAP_SECONDS,
            MAX_IMPLIED_SPEED_KMH,
            OVERLAPPING_OPEN_RIDES,
            QR_EXPIRED_ATTEMPTS_24H,
            DENY_ATTEMPTS_24H,
            DUPLICATE_TAP_ATTEMPTS_24H);

    private GuardFeatureNames() {
    }
}
