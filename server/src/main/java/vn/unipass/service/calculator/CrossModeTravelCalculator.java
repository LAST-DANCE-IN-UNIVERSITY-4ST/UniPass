package vn.unipass.service.calculator;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import vn.unipass.domain.guard.CrossModeHit;
import vn.unipass.domain.guard.GuardTapPoint;

/**
 * Impossible travel between two different transport modes, a rule that runs outside the models (SPECS Q55, Q61). Two consecutive taps of
 * one card count only when their modes differ and both have a stop; a pair on the same mode stays with the model and feature F4.
 */
public final class CrossModeTravelCalculator {

    private CrossModeTravelCalculator() {
    }

    /** Every pair of consecutive taps on different modes whose implied speed is above the mixed-pair ceiling. Source: SPECS Q55, Q61, Q32. */
    public static List<CrossModeHit> impossiblePairs(List<GuardTapPoint> taps, int busCeilingKmh, int metroCeilingKmh) {
        List<GuardTapPoint> sorted = taps.stream().sorted(Comparator.comparing(GuardTapPoint::tappedAt)).toList();
        List<CrossModeHit> hits = new ArrayList<>();
        for (int i = 1; i < sorted.size(); i++) {
            GuardTapPoint previous = sorted.get(i - 1);
            GuardTapPoint current = sorted.get(i);
            if (previous.stop() == null || current.stop() == null || previous.stop().mode() == current.stop().mode()
                    || previous.stop().stopId() == current.stop().stopId()) {
                continue;
            }
            int distance = ImpliedSpeedCalculator.pairDistanceMetres(previous.stop(), current.stop());
            long seconds = Duration.between(previous.tappedAt(), current.tappedAt()).getSeconds();
            OptionalDouble speed = ImpliedSpeedCalculator.speedKmh(distance, seconds);
            int ceiling = SpeedCeilingCalculator.ceilingKmh(previous.stop().mode(), current.stop().mode(), busCeilingKmh, metroCeilingKmh);
            if (speed.isPresent() && speed.getAsDouble() > ceiling) {
                hits.add(new CrossModeHit(previous, current, speed.getAsDouble(), ceiling));
            }
        }
        return hits;
    }
}
