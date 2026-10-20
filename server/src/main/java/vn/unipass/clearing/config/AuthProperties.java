package vn.unipass.clearing.config;

import java.time.Duration;
import java.util.Base64;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Token signing key and lifetime from .env; no default in code, so a missing or weak value stops startup.
 * Source: srs-01 UP-IAM-14, SPECS Q24, P14; HS256 needs a key of at least 256 bits (Nimbus JOSE+JWT).
 */
@ConfigurationProperties(prefix = "unipass.auth")
public record AuthProperties(String jwtSecret, Duration accessTokenTtl, Duration passwordResetTtl) {

    public static final int MIN_KEY_BYTES = 32;

    /** Rejects a missing secret, a key shorter than 32 bytes, and a missing or non-positive lifetime. Source: Q24, P14, Q-A51. */
    public AuthProperties {
        if (jwtSecret == null || jwtSecret.isBlank()) {
            throw new IllegalArgumentException("JWT_SECRET is required");
        }
        if (Base64.getDecoder().decode(jwtSecret.trim()).length < MIN_KEY_BYTES) {
            throw new IllegalArgumentException("JWT_SECRET must decode to at least 32 bytes");
        }
        if (accessTokenTtl == null || accessTokenTtl.isZero() || accessTokenTtl.isNegative()) {
            throw new IllegalArgumentException("JWT_ACCESS_TOKEN_TTL_MINUTES is required");
        }
        if (passwordResetTtl == null || passwordResetTtl.isZero() || passwordResetTtl.isNegative()) {
            throw new IllegalArgumentException("PASSWORD_RESET_TOKEN_TTL_MINUTES is required");
        }
    }

    /** Raw HMAC key bytes. Source: P14. */
    public byte[] jwtKeyBytes() {
        return Base64.getDecoder().decode(jwtSecret.trim());
    }

    /** Hides the secret when the record is printed. Source: rule unipass-spring-boot (Config: do not log a bound secret). */
    @Override
    public String toString() {
        return "AuthProperties[accessTokenTtl=" + accessTokenTtl + ", passwordResetTtl=" + passwordResetTtl + "]";
    }
}
