package vn.unipass.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Supabase Storage connection configuration from .env: where the files live, how long to wait for it, and how long a
 * signed file URL lives. Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94b; docs/database/08-revenue-clearing.md §4.14;
 * .vibe/UNI-86/SPECS.md Q9 (timeouts), Q12 (signed URL lifetime).
 */
@Validated
@ConfigurationProperties(prefix = "unipass.supabase")
public record SupabaseProperties(
        @NotBlank String url,
        @NotBlank String key,
        @NotBlank String bucket,
        @NotNull @Positive Integer readTimeoutSeconds,
        @NotNull @Positive Integer writeTimeoutSeconds,
        @NotNull @Positive Integer signedUrlTtlSeconds) {
}
