package vn.unipass.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-13 TEST.md U18–U21: account lock of srs-01 UP-IAM-12, UP-IAM-13. */
class LoginAttemptsTest {

    // srs-01 UP-IAM-12 (also the .env.example values): 5 failures, 15 minutes.
    private static final LoginAttempts.Rules RULES = new LoginAttempts.Rules(5, Duration.ofMinutes(15));
    private static final Instant T = Instant.parse("2026-10-23T08:00:00Z");

    private static LoginAttempts lockedAt(Instant at) {
        return new LoginAttempts(4, null).recordFailure(at, RULES);
    }

    @Test
    @DisplayName("U18 four failures do not lock; the fifth locks until t + 15 min")
    void u18_fifthFailureLocks() {
        LoginAttempts four = new LoginAttempts(0, null)
                .recordFailure(T, RULES).recordFailure(T, RULES).recordFailure(T, RULES).recordFailure(T, RULES);

        LoginAttempts five = four.recordFailure(T, RULES);

        assertThat(four.isLocked(T)).isFalse();
        assertThat(five.lockedUntil()).isEqualTo(Instant.parse("2026-10-23T08:15:00Z")); // UP-IAM-12
    }

    @Test
    @DisplayName("U19 still locked at +14m59s")
    void u19_lockedBeforeFifteenMinutes() {
        boolean locked = lockedAt(T).isLocked(T.plus(Duration.ofMinutes(14)).plusSeconds(59));

        assertThat(locked).isTrue(); // UP-IAM-12
    }

    @Test
    @DisplayName("U20 open again at +15m01s")
    void u20_opensAfterFifteenMinutes() {
        boolean locked = lockedAt(T).isLocked(T.plus(Duration.ofMinutes(15)).plusSeconds(1));

        assertThat(locked).isFalse(); // UP-IAM-12: opens by itself
    }

    @Test
    @DisplayName("U21 success resets the count; a reset by OTP clears the count and the lock")
    void u21_successAndResetClear() {
        LoginAttempts afterSuccess = new LoginAttempts(3, null).recordSuccess();
        LoginAttempts afterReset = lockedAt(T).clear();

        assertThat(afterSuccess.failedCount()).isZero(); // UP-IAM-12
        assertThat(afterReset.failedCount()).isZero(); // UP-IAM-13
        assertThat(afterReset.lockedUntil()).isNull();
    }
}
