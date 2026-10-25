package vn.unipass.domain.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.function.BiPredicate;
import vn.unipass.domain.auth.OtpVerification.Result;

/**
 * The OTP columns of one tblMfaFactor row: the single pending code and the resend counters.
 * Source: docs/database/01-iam-rbac.md §4.5, srs-01 UP-IAM-13, UP-IAM-22, UNI-11 Q54.
 */
public record OtpState(
        OtpPurpose purpose,
        String codeHash,
        Instant expiresAt,
        int failedCount,
        Instant sentAt,
        int sendCount,
        Instant sendWindowStartAt) {

    /** Limits read from .env (srs-01 UP-IAM-13, UP-IAM-22). */
    public record Rules(
            Duration ttl,
            int maxFailedAttempts,
            Duration resendInterval,
            Duration sendWindow,
            int maxSendsPerWindow) {

        public Rules {
            Objects.requireNonNull(ttl, "ttl");
            Objects.requireNonNull(resendInterval, "resendInterval");
            Objects.requireNonNull(sendWindow, "sendWindow");
        }
    }

    public enum SendDecision {
        ALLOWED,
        RESEND_TOO_SOON,
        SEND_LIMIT_EXCEEDED
    }

    // A factor that never received a code.
    public static OtpState empty() {
        return new OtpState(null, null, null, 0, null, 0, null);
    }

    // True while a code waits to be typed (01 §4.5: OtpHash set).
    public boolean hasPendingCode() {
        return codeHash != null;
    }

    // Decides whether a new code may be sent now: at least the resend interval since the last send,
    // and fewer than the maximum sends in the current window (UP-IAM-22, 01 §4.5).
    public SendDecision checkSend(Instant now, Rules rules) {
        if (sentAt != null && now.isBefore(sentAt.plus(rules.resendInterval()))) {
            return SendDecision.RESEND_TOO_SOON;
        }
        if (sendsInWindow(now, rules) >= rules.maxSendsPerWindow()) {
            return SendDecision.SEND_LIMIT_EXCEEDED;
        }
        return SendDecision.ALLOWED;
    }

    // Stores a new code that replaces any pending one, whatever its purpose, and counts the send (01 §4.5, Q54).
    // The caller checks checkSend first.
    public OtpState issue(String newCodeHash, OtpPurpose newPurpose, Instant now, Rules rules) {
        boolean newWindow = windowExpired(now, rules);
        Instant windowStart = newWindow ? now : sendWindowStartAt;
        int sends = (newWindow ? 0 : sendCount) + 1;
        return new OtpState(newPurpose, newCodeHash, now.plus(rules.ttl()), 0, now, sends, windowStart);
    }

    // Checks a typed code: right purpose, before expiry, and matching the hash.
    // A wrong code counts; the last allowed wrong code deletes the pending code (UP-IAM-13, 01 §4.5).
    public OtpVerification verify(String typedCode, OtpPurpose expectedPurpose, Instant now, Rules rules,
            BiPredicate<String, String> matchesHash) {
        if (!hasPendingCode()) {
            return new OtpVerification(Result.NO_PENDING_CODE, this);
        }
        if (purpose != expectedPurpose) {
            return new OtpVerification(Result.WRONG_PURPOSE, this);
        }
        if (now.isAfter(expiresAt)) {
            return new OtpVerification(Result.EXPIRED, this);
        }
        if (matchesHash.test(typedCode, codeHash)) {
            return new OtpVerification(Result.ACCEPTED, this);
        }
        int failures = failedCount + 1;
        if (failures >= rules.maxFailedAttempts()) {
            return new OtpVerification(Result.WRONG_CODE,
                    new OtpState(null, null, null, failures, sentAt, sendCount, sendWindowStartAt));
        }
        return new OtpVerification(Result.WRONG_CODE,
                new OtpState(purpose, codeHash, expiresAt, failures, sentAt, sendCount, sendWindowStartAt));
    }

    // Deletes the pending code after it was used, because a code works once (01 §4.5).
    public OtpState consume() {
        return new OtpState(null, null, null, failedCount, sentAt, sendCount, sendWindowStartAt);
    }

    private int sendsInWindow(Instant now, Rules rules) {
        return windowExpired(now, rules) ? 0 : sendCount;
    }

    // 01 §4.5: a new window starts when none exists or the current one is older than the window length.
    private boolean windowExpired(Instant now, Rules rules) {
        return sendWindowStartAt == null || now.isAfter(sendWindowStartAt.plus(rules.sendWindow()));
    }
}
