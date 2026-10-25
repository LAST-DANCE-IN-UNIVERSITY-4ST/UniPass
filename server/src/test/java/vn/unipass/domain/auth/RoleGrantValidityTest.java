package vn.unipass.domain.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-13 TEST.md U24–U26: role grant validity of srs-01 UP-IAM-09. */
class RoleGrantValidityTest {

    private static final Instant NOW = Instant.parse("2026-10-23T08:00:00Z");
    private static final Instant YESTERDAY = NOW.minus(Duration.ofDays(1));
    private static final Instant TOMORROW = NOW.plus(Duration.ofDays(1));

    @Test
    @DisplayName("U24 ValidFrom yesterday, no ValidTo: counts")
    void u24_openGrantCounts() {
        assertThat(RoleGrantValidity.isEffective(YESTERDAY, null, NOW)).isTrue(); // UP-IAM-09
    }

    @Test
    @DisplayName("U25 ValidTo yesterday: does not count")
    void u25_endedGrantIgnored() {
        assertThat(RoleGrantValidity.isEffective(YESTERDAY.minus(Duration.ofDays(1)), YESTERDAY, NOW)).isFalse(); // UP-IAM-09
    }

    @Test
    @DisplayName("U26 ValidFrom tomorrow: does not count")
    void u26_futureGrantIgnored() {
        assertThat(RoleGrantValidity.isEffective(TOMORROW, null, NOW)).isFalse(); // UP-IAM-09
    }
}
