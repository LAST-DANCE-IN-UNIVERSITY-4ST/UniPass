package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Tap/ride tuning from env (UNI-100 Q1 a, Q6 a). Source: .vibe/UNI-100/SPECS.md Q1, Q6. */
@ConfigurationProperties(prefix = "unipass.ride")
public record RideProperties(
        int maxOpenHours,
        int fraudMinTravelSeconds) {
}
