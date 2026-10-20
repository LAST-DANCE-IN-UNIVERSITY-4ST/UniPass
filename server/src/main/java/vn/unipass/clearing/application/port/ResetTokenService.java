package vn.unipass.clearing.application.port;

import java.time.Instant;
import java.util.UUID;

/** Short-lived token proving a correct reset OTP; it carries PasswordChangedAt so it works once. Source: SPECS §4.11 (B44, Q-A51). */
public interface ResetTokenService {

    /** Issues a token for the account bound to its current PasswordChangedAt (epoch millis, 0 when empty). Source: B44. */
    ResetToken issue(UUID accountId, long passwordChangedAtMillis);

    /** Reads a token; an expired, foreign or non-reset token fails with ResetTokenInvalid. Source: B44, Q-A52. */
    ResetClaims read(String value);

    /** The signed token and its expiry. Source: B42. */
    record ResetToken(String value, Instant expiresAt) {
    }

    /** What the token proves. Source: B44. */
    record ResetClaims(UUID accountId, long passwordChangedAtMillis) {
    }
}
