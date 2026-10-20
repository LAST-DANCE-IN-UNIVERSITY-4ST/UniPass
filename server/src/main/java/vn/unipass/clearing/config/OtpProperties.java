package vn.unipass.clearing.config;

import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** OTP hash key, dev mailbox and sender address from .env; no defaults. Source: srs-01 UP-IAM-16, SPECS P9, P14, P16. */
@ConfigurationProperties(prefix = "unipass.otp")
public record OtpProperties(String hashSecret, String devMailbox, String from) {

    /** Rejects a missing or short hash key and a missing mailbox or sender. Source: P9, P14. */
    public OtpProperties {
        if (hashSecret == null || hashSecret.isBlank()
                || Base64.getDecoder().decode(hashSecret.trim()).length < AuthProperties.MIN_KEY_BYTES) {
            throw new IllegalArgumentException("OTP_HASH_SECRET must decode to at least 32 bytes");
        }
        if (devMailbox == null || devMailbox.isBlank()) {
            throw new IllegalArgumentException("OTP_DEV_MAILBOX is required");
        }
        if (from == null || from.isBlank()) {
            throw new IllegalArgumentException("MAIL_FROM is required");
        }
    }

    /** Raw HMAC key bytes. Source: P9. */
    public byte[] hashKeyBytes() {
        return Base64.getDecoder().decode(hashSecret.trim());
    }

    /** Hides the secret when the record is printed. Source: rule unipass-spring-boot (Config). */
    @Override
    public String toString() {
        return "OtpProperties[devMailbox=" + devMailbox + ", from=" + from + "]";
    }
}
