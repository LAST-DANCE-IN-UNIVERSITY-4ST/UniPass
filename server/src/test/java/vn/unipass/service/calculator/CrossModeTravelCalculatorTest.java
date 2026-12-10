package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.domain.guard.GuardMode;
import vn.unipass.domain.guard.GuardStopPoint;
import vn.unipass.domain.guard.GuardTapPoint;

/** UNI-97 TEST.md U20: the cross-mode rule (SPECS Q55, Q61, Q32): only different modes, mixed-pair ceiling 80 km/h, a pair with no stop is skipped. */
class CrossModeTravelCalculatorTest {

    private static final OffsetDateTime T0 = OffsetDateTime.parse("2026-12-04T08:00:00+07:00");
    private static final int BUS_CEILING = 70;
    private static final int METRO_CEILING = 80;

    // Two stops 6,656 m apart along one variant (cumulative distance), so no coordinates are needed.
    private static GuardTapPoint tap(long seconds, int stopId, int cumulativeM, GuardMode mode) {
        return new GuardTapPoint(T0.plusSeconds(seconds), 1, new GuardStopPoint(stopId, 21.0, 105.8, 7, cumulativeM, mode));
    }

    @Test
    @DisplayName("U20 metro then bus, 6,656 m in 240 s (99.84 km/h) is impossible against the mixed ceiling 80")
    void differentModesTooFast() {
        var hits = CrossModeTravelCalculator.impossiblePairs(
                java.util.List.of(tap(0, 1, 0, GuardMode.METRO), tap(240, 2, 6656, GuardMode.BUS)), BUS_CEILING, METRO_CEILING);

        assertThat(hits).hasSize(1);
        assertThat(hits.get(0).ceilingKmh()).isEqualTo(80);
        assertThat(hits.get(0).speedKmh()).isGreaterThan(99.0);
    }

    @Test
    @DisplayName("U20 the same pair in 300 s (79.87 km/h) is possible")
    void differentModesInTime() {
        var hits = CrossModeTravelCalculator.impossiblePairs(
                java.util.List.of(tap(0, 1, 0, GuardMode.METRO), tap(300, 2, 6656, GuardMode.BUS)), BUS_CEILING, METRO_CEILING);

        assertThat(hits).isEmpty();
    }

    @Test
    @DisplayName("U20 two bus taps are not this rule's business (the model and F4 handle them)")
    void sameModeIsIgnored() {
        var hits = CrossModeTravelCalculator.impossiblePairs(
                java.util.List.of(tap(0, 1, 0, GuardMode.BUS), tap(240, 2, 6656, GuardMode.BUS)), BUS_CEILING, METRO_CEILING);

        assertThat(hits).isEmpty();
    }

    @Test
    @DisplayName("U20 a tap with no stop is skipped (Q10 a, Q61)")
    void missingStopIsSkipped() {
        var hits = CrossModeTravelCalculator.impossiblePairs(
                java.util.List.of(tap(0, 1, 0, GuardMode.METRO), new GuardTapPoint(T0.plusSeconds(60), 1, null)), BUS_CEILING, METRO_CEILING);

        assertThat(hits).isEmpty();
    }
}
