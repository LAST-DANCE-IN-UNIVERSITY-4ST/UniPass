package vn.unipass.service.calculator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.UUID;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The rules of an idempotency key that need no database: how the stored key is built, how long a client key may be, how a
 * command is fingerprinted, and when a row expires. Pure.
 * Source: docs/database/11-system-audit.md §4.3; UNI-29 Q2, Q6, Q7, Q9, Q10.
 */
public final class IdempotencyKeys {

    /** Longest key a client may send. 120 (the column) minus the longest prefix "TICKET_ORDER:" + 36-char UUID + ":" (Q10 a). */
    public static final int CLIENT_KEY_MAX = 70;

    /** Width of tblIdempotencyKey.IdempotencyKey in V12. */
    public static final int STORED_KEY_MAX = 120;

    /** How long a row is kept (Q6). */
    public static final Duration TTL = Duration.ofDays(7);

    /** Stands in for the user when the caller is a system, not a logged-in person (Q9). */
    public static final String SYSTEM_SEGMENT = "SYSTEM";

    private IdempotencyKeys() {}

    /**
     * Builds {@code <SCOPE>:<user id or SYSTEM>:<client key>}. A blank client key or one longer than 70 characters throws
     * IDEMPOTENCY_KEY_INVALID. The client key is kept as sent: no trimming, any characters (UNI-29 D5).
     */
    public static String storedKey(IdempotencyScope scope, UUID userAccountId, String clientKey) {
        if (scope == null) {
            throw new IllegalArgumentException("An idempotency key needs a scope");
        }
        if (clientKey == null || clientKey.isBlank() || clientKey.length() > CLIENT_KEY_MAX) {
            throw new AppException(ErrorCode.IDEMPOTENCY_KEY_INVALID);
        }
        String key = scope.name() + ":" + (userAccountId == null ? SYSTEM_SEGMENT : userAccountId) + ":" + clientKey;
        if (key.length() > STORED_KEY_MAX) {
            // Only a scope with a longer name than today's four (TICKET_ORDER, PAYMENT, WALLET_TOPUP, REFUND) can reach this.
            throw new IllegalStateException("Stored idempotency key is " + key.length() + " characters, the column holds " + STORED_KEY_MAX);
        }
        return key;
    }

    /** SHA-256 of the fingerprint as 64 hex characters. A blank fingerprint is a programming error (Q7 a). */
    public static String requestHash(String fingerprint) {
        if (fingerprint == null || fingerprint.isBlank()) {
            throw new IllegalArgumentException("A command fingerprint must not be blank");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(fingerprint.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is missing from this JVM", e);
        }
    }

    /** The time a row created now stops being used: 7 days later (Q6). */
    public static OffsetDateTime expiresAt(OffsetDateTime createdAt) {
        return createdAt.plus(TTL);
    }

    /** True only when the time is after ExpiresAt; exactly at ExpiresAt the row still counts (D4, Q6 "quá"). */
    public static boolean isExpired(OffsetDateTime expiresAt, OffsetDateTime now) {
        return now.isAfter(expiresAt);
    }
}
