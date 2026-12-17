package vn.unipass.domain.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import vn.unipass.enums.UserType;

/**
 * Absolute session age limit, counted from the session's creation time. Spring Session has no such limit.
 * Source: srs-01 UP-IAM-23 (3), UP-IAM-24, docs/database/01-iam-rbac.md §4.4.
 */
public record SessionLifetime(Duration staffMaxLifetime, Duration passengerMaxLifetime) {

    public SessionLifetime {
        Objects.requireNonNull(staffMaxLifetime, "staffMaxLifetime");
        Objects.requireNonNull(passengerMaxLifetime, "passengerMaxLifetime");
    }

    // True when a staff session is older than 8 hours or a passenger session older than 30 days (values from .env).
    public boolean isExpired(Instant createdAt, UserType userType, Instant now) {
        Duration limit = userType == UserType.PASSENGER ? passengerMaxLifetime : staffMaxLifetime;
        return now.isAfter(createdAt.plus(limit));
    }
}
