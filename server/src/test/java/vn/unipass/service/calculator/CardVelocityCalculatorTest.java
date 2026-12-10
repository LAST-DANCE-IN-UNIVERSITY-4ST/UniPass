package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-97 TEST.md U21: the card rule (SPECS Q60, Q73): 5 in 15 minutes or 10 in 60 minutes, boundary included. */
class CardVelocityCalculatorTest {

    private static final OffsetDateTime T0 = OffsetDateTime.parse("2026-12-04T10:00:00+07:00");

    private static List<OffsetDateTime> everyMinutes(int count, int stepMinutes) {
        return IntStream.range(0, count).mapToObj(i -> T0.plusMinutes((long) i * stepMinutes)).toList();
    }

    private static boolean fires(List<OffsetDateTime> times) {
        return CardVelocityCalculator.firstBreach(times, 5, 15, 10, 60).isPresent();
    }

    @Test
    @DisplayName("U21 5 refused taps in 15 minutes fire")
    void fiveInFifteen() {
        assertThat(fires(everyMinutes(5, 3))).isTrue();
    }

    @Test
    @DisplayName("U21 4 in 15 minutes and 9 in 60 minutes do not fire")
    void belowBothRules() {
        assertThat(fires(everyMinutes(4, 3))).isFalse();
        assertThat(fires(everyMinutes(9, 7))).isFalse();
    }

    @Test
    @DisplayName("U21 10 in 60 minutes fire (long rule)")
    void tenInSixty() {
        assertThat(fires(everyMinutes(10, 6))).isTrue();
    }

    @Test
    @DisplayName("U21 5 taps spread over 20 minutes do not fire")
    void fiveOverTwenty() {
        assertThat(fires(everyMinutes(5, 5))).isFalse();
    }

    @Test
    @DisplayName("U21 the boundary counts as inside: exactly 15:00 for 5 taps, exactly 60:00 for 10 taps (Q73)")
    void boundaryIsInside() {
        List<OffsetDateTime> short15 = List.of(T0, T0.plusMinutes(3), T0.plusMinutes(7), T0.plusMinutes(11), T0.plusMinutes(15));
        List<OffsetDateTime> long60 = IntStream.range(0, 10).mapToObj(i -> i == 9 ? T0.plusMinutes(60) : T0.plusMinutes(i * 6L)).toList();

        assertThat(fires(short15)).isTrue();
        assertThat(CardVelocityCalculator.firstBreach(short15, 5, 15, 10, 60).orElseThrow().windowMinutes()).isEqualTo(15);
        assertThat(fires(long60)).isTrue();
    }
}
