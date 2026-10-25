package vn.unipass.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.UserType;

/** UNI-13 TEST.md U22–U23: absolute session age of srs-01 UP-IAM-23 (3), UP-IAM-24. */
class SessionLifetimeTest {

    // srs-01 UP-IAM-23 (3), UP-IAM-24 (also the .env.example values): staff 8 hours, passenger 30 days.
    private static final SessionLifetime LIFETIME = new SessionLifetime(Duration.ofHours(8), Duration.ofDays(30));
    private static final Instant T = Instant.parse("2026-10-23T08:00:00Z");

    @Test
    @DisplayName("U22 staff session: valid at 7h59m, expired at 8h01m")
    void u22_staffEightHours() {
        boolean at7h59 = LIFETIME.isExpired(T, UserType.STAFF, T.plus(Duration.ofHours(7).plusMinutes(59)));
        boolean at8h01 = LIFETIME.isExpired(T, UserType.STAFF, T.plus(Duration.ofHours(8).plusMinutes(1)));

        assertThat(at7h59).isFalse(); // UP-IAM-23 (3)
        assertThat(at8h01).isTrue();
    }

    @Test
    @DisplayName("U23 passenger session: valid at 29d23h59m, expired at 30d1m")
    void u23_passengerThirtyDays() {
        boolean before = LIFETIME.isExpired(T, UserType.PASSENGER,
                T.plus(Duration.ofDays(29).plusHours(23).plusMinutes(59)));
        boolean after = LIFETIME.isExpired(T, UserType.PASSENGER, T.plus(Duration.ofDays(30).plusMinutes(1)));

        assertThat(before).isFalse(); // UP-IAM-24
        assertThat(after).isTrue();
    }
}
