package vn.unipass.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Notification settings from .env: retention, how often the sender scans, the retry limit and delays, the SSE heartbeat,
 * the Redis channel and the time zone of quiet hours. No default value in the code.
 * Source: .vibe/UNI-81/SPECS.md B10, Q12, Q13, Q14; docs/database/11-system-audit.md NOTIFICATION_RETENTION_DAYS, DEFAULT_TZ.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.notification")
public record NotificationProperties(
        @NotNull @Positive Integer retentionDays,
        @NotNull Duration dispatchInterval,
        @NotNull @Positive Integer maxAttempts,
        @NotEmpty List<Duration> retryDelays,
        @NotNull Duration sseHeartbeat,
        @NotBlank String redisChannel,
        @NotBlank String timezone) {
}
