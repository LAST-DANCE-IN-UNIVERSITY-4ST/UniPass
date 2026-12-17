package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.unipass.enums.IdempotencyScope;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/** UNI-29 TEST.md U1 to U7: the pure rules of an idempotency key. No Spring, no database. */
class IdempotencyKeysTest {

    private static final UUID USER = UUID.fromString("00000000-0000-7000-8000-000000000001");

    @Test
    @DisplayName("UNI-29 U1 stored key is SCOPE:user:client key (1.6, Q2, Q9)")
    void u1_storedKeyHasThreeSegments() {
        assertThat(IdempotencyKeys.storedKey(IdempotencyScope.PAYMENT, USER, "abc"))
                .isEqualTo("PAYMENT:00000000-0000-7000-8000-000000000001:abc");
    }

    @Test
    @DisplayName("UNI-29 U2 a system caller has the SYSTEM segment (Q9)")
    void u2_systemCallerSegment() {
        assertThat(IdempotencyKeys.storedKey(IdempotencyScope.TICKET_ORDER, null, "abc")).isEqualTo("TICKET_ORDER:SYSTEM:abc");
    }

    @Test
    @DisplayName("UNI-29 U3a client key of 1 and of 70 characters is accepted, and the longest stored key is exactly 120 (Q2 (3), Q10 a)")
    void u3a_clientKeyBounds() {
        assertThat(IdempotencyKeys.storedKey(IdempotencyScope.PAYMENT, USER, "a")).endsWith(":a");
        assertThat(IdempotencyKeys.storedKey(IdempotencyScope.PAYMENT, USER, "a".repeat(70))).hasSize(7 + 1 + 36 + 1 + 70);
        assertThat(IdempotencyKeys.storedKey(IdempotencyScope.TICKET_ORDER, USER, "a".repeat(70))).hasSize(120);
    }

    @ParameterizedTest(name = "U3b key of length {0} is refused")
    @MethodSource("badClientKeys")
    @DisplayName("UNI-29 U3b a missing, empty, blank or 71-character client key is IDEMPOTENCY_KEY_INVALID (Q2 (3), Q10 a)")
    void u3b_badClientKey(String bad) {
        AppException error = assertThrows(AppException.class, () -> IdempotencyKeys.storedKey(IdempotencyScope.PAYMENT, USER, bad));

        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.IDEMPOTENCY_KEY_INVALID);
    }

    static Stream<String> badClientKeys() {
        return Stream.of(null, "", "   ", "a".repeat(71));
    }

    @Test
    @DisplayName("UNI-29 U4 request hash is SHA-256 in 64 hex characters, stable, and sensitive to one character (1.4, Q7 a)")
    void u4_requestHash() {
        // SHA-256 of "abc": the standard test vector of FIPS 180-2.
        String abc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";

        assertThat(IdempotencyKeys.requestHash("abc")).isEqualTo(abc).hasSize(64);
        assertThat(IdempotencyKeys.requestHash("abc")).isEqualTo(IdempotencyKeys.requestHash("abc"));
        assertThat(IdempotencyKeys.requestHash("abd")).isNotEqualTo(abc);
    }

    @Test
    @DisplayName("UNI-29 U5 a row created now expires 7 days later (Q6)")
    void u5_expiresInSevenDays() {
        assertThat(IdempotencyKeys.expiresAt(OffsetDateTime.parse("2026-10-29T00:00:00Z")))
                .isEqualTo(OffsetDateTime.parse("2026-11-05T00:00:00Z"));
    }

    @Test
    @DisplayName("UNI-29 U6 a row is expired only after ExpiresAt, not at it (Q6 'quá', D4)")
    void u6_expiryBoundary() {
        OffsetDateTime expiresAt = OffsetDateTime.parse("2026-11-05T00:00:00Z");

        assertThat(IdempotencyKeys.isExpired(expiresAt, expiresAt.minusSeconds(1))).isFalse();
        assertThat(IdempotencyKeys.isExpired(expiresAt, expiresAt)).isFalse();
        assertThat(IdempotencyKeys.isExpired(expiresAt, expiresAt.plusSeconds(1))).isTrue();
    }

    @ParameterizedTest(name = "U7 fingerprint [{0}] is refused")
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    @DisplayName("UNI-29 U7 a blank fingerprint is refused, so two different commands never share a hash (Q7 a)")
    void u7_blankFingerprintRefused(String bad) {
        assertThrows(IllegalArgumentException.class, () -> IdempotencyKeys.requestHash(bad));
    }
}
