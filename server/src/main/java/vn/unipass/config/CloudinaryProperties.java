package vn.unipass.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Cloudinary connection from .env, read only when STORAGE_PROVIDER=cloudinary: the account, how long to wait for the service,
 * and how long the screen may reuse a signed file URL. Source: .vibe/UNI-86/SPECS.md Q9 (timeouts), Q12 (300 seconds), Q16, Q22.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.cloudinary")
public record CloudinaryProperties(
        @NotBlank String cloudName,
        @NotBlank String apiKey,
        @NotBlank String apiSecret,
        @NotNull @Positive Integer signedUrlTtlSeconds,
        @NotNull @Positive Integer timeoutSeconds) {
}
