package vn.unipass.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Statement dispute evidence file limits from .env.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-29, Q94c; docs/database/08-revenue-clearing.md §4.14.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.evidence")
public record EvidenceProperties(
        @NotNull @Positive Long maxFileSizeBytes,
        @NotNull @Positive Integer maxFilesPerStatement) {
}

