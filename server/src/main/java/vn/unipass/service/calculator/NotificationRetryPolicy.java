package vn.unipass.service.calculator;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import vn.unipass.domain.notification.NextAttempt;

/**
 * Decides what follows a failed send: the delay before the next attempt, or FAILED once the limit is reached.
 * Pure logic, no Spring state, no I/O. Source: .vibe/UNI-81/SPECS.md Q12 (3 attempts, waits 1 minute then 5 minutes).
 */
public final class NotificationRetryPolicy {

    private NotificationRetryPolicy() {
    }

    /** failedAttempts counts the attempts that have failed, including the one just made; the last delay is reused when the list is short. Source: UNI-81 Q12. */
    public static NextAttempt next(int failedAttempts, OffsetDateTime now, int maxAttempts, List<Duration> delays) {
        if (failedAttempts >= maxAttempts || delays.isEmpty()) {
            return new NextAttempt(true, now);
        }
        Duration delay = delays.get(Math.min(failedAttempts - 1, delays.size() - 1));
        return new NextAttempt(false, now.plus(delay));
    }
}
