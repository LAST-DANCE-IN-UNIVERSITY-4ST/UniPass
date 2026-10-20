package vn.unipass.clearing.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.OtpExpired;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.error.OtpResendTooSoon;
import vn.unipass.clearing.domain.error.OtpWrong;

/** A verification factor and its one pending OTP. Source: docs/database/01-iam-rbac.md §4.5, srs-01 UP-IAM-13. */
public final class MfaFactor {

    public static final Duration OTP_LIFETIME = Duration.ofMinutes(3);
    public static final int MAX_WRONG_CODES = 5;
    public static final Duration RESEND_WAIT = Duration.ofSeconds(60);

    private final UUID id;
    private final UUID userAccountId;
    private final FactorType factorType;
    private String destination;
    private String otpHash;
    private Instant otpExpiresAt;
    private int otpFailedCount;
    private boolean verified;

    /** Rebuilds a factor from stored values. Source: 01 §4.5. */
    public MfaFactor(UUID id, UUID userAccountId, FactorType factorType, String destination, String otpHash,
            Instant otpExpiresAt, int otpFailedCount, boolean verified) {
        this.id = Objects.requireNonNull(id, "id");
        this.userAccountId = Objects.requireNonNull(userAccountId, "userAccountId");
        this.factorType = Objects.requireNonNull(factorType, "factorType");
        this.destination = destination;
        this.otpHash = otpHash;
        this.otpExpiresAt = otpExpiresAt;
        this.otpFailedCount = otpFailedCount;
        this.verified = verified;
    }

    /** Creates a factor with no pending code. Source: 01 §4.5, SPECS P16, P22. */
    public static MfaFactor create(UUID id, UUID userAccountId, FactorType factorType, String destination,
            boolean verified) {
        return new MfaFactor(id, userAccountId, factorType, destination, null, null, 0, verified);
    }

    /** Stores a new code hash valid for 3 minutes; refuses a resend within 60 seconds of the pending code. Source: UP-IAM-13, P10. */
    public Instant issueChallenge(String newOtpHash, Instant now) {
        if (otpHash != null) {
            Instant issuedAt = otpExpiresAt.minus(OTP_LIFETIME);
            if (now.isBefore(issuedAt.plus(RESEND_WAIT))) {
                throw new OtpResendTooSoon();
            }
        }
        otpHash = Objects.requireNonNull(newOtpHash, "newOtpHash");
        otpExpiresAt = now.plus(OTP_LIFETIME);
        otpFailedCount = 0;
        return otpExpiresAt;
    }

    /**
     * Checks an entered code against the pending one: one use only, 3-minute life, cancelled after five wrong tries.
     * Returns the rejection to raise, or empty when accepted. Source: UP-IAM-13, docs/database/01-iam-rbac.md §4.5.
     */
    public Optional<AuthError> checkChallenge(Predicate<String> codeMatchesHash, Instant now) {
        if (otpHash == null) {
            return Optional.of(new OtpNotPending());
        }
        if (now.isAfter(otpExpiresAt)) {
            clearChallenge();
            return Optional.of(new OtpExpired());
        }
        if (!codeMatchesHash.test(otpHash)) {
            otpFailedCount++;
            int remaining = MAX_WRONG_CODES - otpFailedCount;
            if (remaining <= 0) {
                clearChallenge();
                return Optional.of(new OtpWrong(0));
            }
            return Optional.of(new OtpWrong(remaining));
        }
        clearChallenge();
        verified = true;
        return Optional.empty();
    }

    /** Points the factor at a new address while it is not yet verified. Source: SPECS P12. */
    public void changeUnverifiedDestination(String newDestination) {
        if (!verified) {
            destination = newDestination;
        }
    }

    /** Drops the pending code so it cannot be used again. Source: UP-IAM-13 (one use, cancel after five wrong tries). */
    private void clearChallenge() {
        otpHash = null;
        otpExpiresAt = null;
        otpFailedCount = 0;
    }

    /** Factor id, part of the OTP hash input. Source: P9. */
    public UUID id() {
        return id;
    }

    /** Owning account. Source: 01 §4.5. */
    public UUID userAccountId() {
        return userAccountId;
    }

    /** Channel kind. Source: 01 §4.5. */
    public FactorType factorType() {
        return factorType;
    }

    /** Email or E.164 number the code is meant for. Source: 01 §4.5. */
    public Optional<String> destination() {
        return Optional.ofNullable(destination);
    }

    /** Hash of the pending code. Source: 01 §4.5. */
    public Optional<String> otpHash() {
        return Optional.ofNullable(otpHash);
    }

    /** Expiry of the pending code. Source: UP-IAM-13. */
    public Optional<Instant> otpExpiresAt() {
        return Optional.ofNullable(otpExpiresAt);
    }

    /** Wrong tries on the pending code. Source: UP-IAM-13. */
    public int otpFailedCount() {
        return otpFailedCount;
    }

    /** Whether a code sent here has been entered correctly. Source: 01 §4.5, P22. */
    public boolean verified() {
        return verified;
    }
}
