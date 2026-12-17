package vn.unipass.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * How long a browser may keep a photo that the API served after checking the caller's permission (Cache-Control: private).
 * 0 means no cache. Source: .vibe/UNI-86/SPECS.md Q12 (CCCD photos stay behind the API), Q14 (300 seconds).
 */
@Validated
@ConfigurationProperties(prefix = "unipass.file-cache")
public record FileCacheProperties(@NotNull @PositiveOrZero Integer privateMaxAgeSeconds) {
}
