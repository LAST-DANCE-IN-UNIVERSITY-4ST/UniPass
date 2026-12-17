package vn.unipass.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Mail settings from .env. {@code webBaseUrl} is the address of the web the buttons in a mail open; it has no default,
 * so a missing value stops the server. Source: .vibe/UNI-98/SPECS.md B5, B6, Q2 A.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.mail")
public record MailProperties(
        @NotBlank @Pattern(regexp = "https?://\\S+", message = "WEB_BASE_URL must start with http:// or https://") String webBaseUrl) {

    // The web address without the slashes at its end, so a path that starts with a slash can follow it (SPECS T9).
    public MailProperties {
        if (webBaseUrl != null) {
            webBaseUrl = webBaseUrl.strip().replaceAll("/+$", "");
        }
    }

    // The full address of a page of the web: the base, then the path (which starts with a slash).
    public String pageUrl(String path) {
        return webBaseUrl + path;
    }
}
