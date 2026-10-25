package vn.unipass.domain.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Consecutive failed logins and the temporary lock of one account (FailedLoginCount, LockedUntil).
 * Source: srs-01 UP-IAM-12, UP-IAM-13, UNI-13 Q67.
 */
public record LoginAttempts(int failedCount, Instant lockedUntil) {

    /** Limits read from .env (UP-IAM-12). */
    public record Rules(int maxFailedAttempts, Duration lockDuration) {

        public Rules {
            Objects.requireNonNull(lockDuration, "lockDuration");
        }
    }

    // True while the lock lasts; it opens by itself when the time passes (UP-IAM-12, Q67).
    public boolean isLocked(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }

    // Counts one wrong password or wrong staff login OTP; the last allowed failure locks the account (UP-IAM-12).
    // After an expired lock the count starts again, so the next lock needs another full series of failures.
    public LoginAttempts recordFailure(Instant now, Rules rules) {
        int previous = lockedUntil != null && !isLocked(now) ? 0 : failedCount;
        int failures = previous + 1;
        if (failures >= rules.maxFailedAttempts()) {
            return new LoginAttempts(failures, now.plus(rules.lockDuration()));
        }
        return new LoginAttempts(failures, null);
    }

    // A successful login (for staff: password and OTP) resets the count (UP-IAM-12).
    public LoginAttempts recordSuccess() {
        return new LoginAttempts(0, null);
    }

    // A password reset by OTP opens the lock and resets the count (UP-IAM-13).
    public LoginAttempts clear() {
        return new LoginAttempts(0, null);
    }
}
