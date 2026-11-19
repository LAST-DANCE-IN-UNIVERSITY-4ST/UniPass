package vn.unipass.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Outbound mail transport. Local dev uses {@code smtp} (Mailpit). Render free tier blocks SMTP; use {@code resend_api}
 * (HTTPS) with {@code MAIL_PASSWORD} as the Resend API key.
 */
@ConfigurationProperties(prefix = "unipass.mail")
public record MailProperties(String transport, String resendApiUrl, String resendApiKey) {

    public boolean useResendApi() {
        return "resend_api".equalsIgnoreCase(transport == null ? "" : transport.strip());
    }
}