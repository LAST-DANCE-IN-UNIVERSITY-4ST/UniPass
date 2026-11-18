package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.TapSessionResolver.Decision;

/** UNI-90 TEST.md U12 to U14 and the hard interchange cases: does a tap-in repeat the open ride or close it and open another. */
class TapSessionResolverTest {

    private static final OffsetDateTime BOARDED = OffsetDateTime.parse("2026-11-16T08:00:00+07:00");
    private static final int WINDOW = 30;

    @Test
    @DisplayName("U12 Q3: same route and same trip key, any stop of a bus reader, is a replay")
    void sameTripIsReplayForBusReader() {
        Decision decision = TapSessionResolver.decideTapIn(
                7, 100, "SHIFT:5", BOARDED, 7, 101, true, Optional.of("SHIFT:5"), BOARDED.plusMinutes(3), WINDOW);
        assertThat(decision).isEqualTo(Decision.REPLAY);
    }

    @Test
    @DisplayName("U13 Q5: another route, or another shift of the same route, closes the open ride and opens a new one")
    void otherRouteOrShift() {
        assertThat(TapSessionResolver.decideTapIn(
                7, 100, "SHIFT:5", BOARDED, 8, 100, true, Optional.of("SHIFT:5"), BOARDED.plusMinutes(3), WINDOW))
                .isEqualTo(Decision.CLOSE_AND_OPEN);
        assertThat(TapSessionResolver.decideTapIn(
                7, 100, "SHIFT:5", BOARDED, 7, 100, true, Optional.of("SHIFT:6"), BOARDED.plusMinutes(3), WINDOW))
                .isEqualTo(Decision.CLOSE_AND_OPEN);
    }

    @Test
    @DisplayName("U14 Q7: a metro gate at another station is not a replay, even in the same trip")
    void metroOtherStation() {
        assertThat(TapSessionResolver.decideTapIn(
                2, 10, "2A:OUT:06:10", BOARDED, 2, 12, false, Optional.of("2A:OUT:06:10"), BOARDED.plusMinutes(5), WINDOW))
                .isEqualTo(Decision.CLOSE_AND_OPEN);
        assertThat(TapSessionResolver.decideTapIn(
                2, 10, "2A:OUT:06:10", BOARDED, 2, 10, false, Optional.of("2A:OUT:06:10"), BOARDED.plusMinutes(5), WINDOW))
                .isEqualTo(Decision.REPLAY);
    }

    @Test
    @DisplayName("T3 T14 T15: with no timetable, the same station inside N minutes repeats, at N minutes it is a new trip")
    void unscheduledUsesTheWindow() {
        assertThat(TapSessionResolver.decideTapIn(
                3, 50, null, BOARDED, 3, 50, false, Optional.empty(), BOARDED.plusMinutes(29), WINDOW)).isEqualTo(Decision.REPLAY);
        assertThat(TapSessionResolver.decideTapIn(
                3, 50, null, BOARDED, 3, 50, false, Optional.empty(), BOARDED.plusMinutes(30), WINDOW)).isEqualTo(Decision.CLOSE_AND_OPEN);
    }

    @Test
    @DisplayName("Q1 T3: a ride stored with a trip key never merges with a tap that has none (the timetable moved on)")
    void scheduledRideDoesNotMergeWithUnscheduledTap() {
        assertThat(TapSessionResolver.decideTapIn(
                2, 10, "2A:OUT:06:10", BOARDED, 2, 10, false, Optional.empty(), BOARDED.plusMinutes(2), WINDOW))
                .isEqualTo(Decision.CLOSE_AND_OPEN);
    }

    @Test
    @DisplayName("Q3: a tap at the open ride's missing origin stop never repeats it")
    void unknownOriginIsNotAReplay() {
        assertThat(TapSessionResolver.decideTapIn(
                3, null, null, BOARDED, 3, 50, false, Optional.empty(), BOARDED.plusMinutes(1), WINDOW))
                .isEqualTo(Decision.CLOSE_AND_OPEN);
    }
}
