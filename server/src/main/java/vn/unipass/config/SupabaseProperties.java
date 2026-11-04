package vn.unipass.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Supabase Storage connection configuration from .env.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94b; docs/database/08-revenue-clearing.md §4.14.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.supabase")
public record SupabaseProperties(
        @NotBlank String url,
        @NotBlank String key,
        @NotBlank String bucket) {
}

