package vn.unipass.domain.notification;

import java.time.OffsetDateTime;

/** What to do after a failed send: wait until nextAt, or give up when failed is true. Source: UNI-81 Q12. */
public record NextAttempt(boolean failed, OffsetDateTime nextAt) {
}
