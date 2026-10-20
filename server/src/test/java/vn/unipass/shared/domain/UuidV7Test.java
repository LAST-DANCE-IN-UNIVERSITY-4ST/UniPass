package vn.unipass.shared.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit behaviors U17–U18 of .vibe/UNI-13/TEST.md (RFC 9562 §5.7). */
class UuidV7Test {

    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");

    @Test
    @DisplayName("U17 version is 7 and variant is the RFC variant")
    void u17_versionAndVariant() {
        UUID id = UuidV7.next(Clock.fixed(T0, ZoneOffset.UTC), new Random(42));

        assertThat(id.version()).isEqualTo(7); // RFC 9562 §5.7
        assertThat(id.variant()).isEqualTo(2);
    }

    @Test
    @DisplayName("U18 an id from one millisecond later sorts after the earlier one")
    void u18_laterMillisecondSortsAfter() {
        UUID earlier = UuidV7.next(Clock.fixed(T0, ZoneOffset.UTC), new Random(1));
        UUID later = UuidV7.next(Clock.fixed(T0.plusMillis(1), ZoneOffset.UTC), new Random(1));

        assertThat(later.toString()).isGreaterThan(earlier.toString()); // RFC 9562 §5.7
    }
}
