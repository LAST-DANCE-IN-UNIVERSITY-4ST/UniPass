package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tap tuning from the environment: the radius within which a GPS fix matches a bus stop, and the minutes window that decides
 * "same trip" when no schedule applies. Both numbers are demo assumptions of UNI-90 (no document gives them).
 * Source: .vibe/UNI-90/SPECS.md U2, T2, T3.
 */
@ConfigurationProperties(prefix = "unipass.tap")
public record TapProperties(
        int gpsStopRadiusMeters,
        int sameTripMinutes) {
}
