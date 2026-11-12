package vn.unipass.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Clearing settings from .env: how many days an operator has to answer a statement, and how often the server looks for
 * overdue ones. Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 1, §13.2; .vibe/UNI-73/SPECS.md Q3.
 * voidEnabled turns the "void a settlement run" action on or off (demo only). Source: .vibe/UNI-88/SPECS.md Q6.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.clearing")
public record ClearingProperties(
        @NotNull @Positive Integer autoConfirmDays,
        @NotNull Duration autoConfirmScanInterval,
        @NotNull Boolean voidEnabled) {
}
