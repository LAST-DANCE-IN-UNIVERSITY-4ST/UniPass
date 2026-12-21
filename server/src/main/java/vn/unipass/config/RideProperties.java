package vn.unipass.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Tap/ride tuning from env (UNI-100 Q1 a, Q6 a). Source: .vibe/UNI-100/SPECS.md Q1, Q6. */
@Validated
@ConfigurationProperties(prefix = "unipass.ride")
public record RideProperties(
        int maxOpenHours,
        int fraudMinTravelSeconds,
        @Positive int intermodalWindowMinutes) {
}
