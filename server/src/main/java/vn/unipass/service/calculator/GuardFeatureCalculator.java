package vn.unipass.service.calculator;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalLong;
import java.util.Set;
import vn.unipass.domain.guard.GuardRideInterval;
import vn.unipass.domain.guard.GuardTapPoint;

/** Pure formulas for the AI Guard features of one card (SPECS Q34 a, Q10 a, Q31 a). No database here, so they can be tested alone. */
public final class GuardFeatureCalculator {

    private static final Duration DEVICE_WINDOW = Duration.ofMinutes(10);

    private GuardFeatureCalculator() {
    }

    /** F2: the most distinct devices seen in any 10-minute window starting at one of the taps. Source: de-xuat §4 (F2). */
    public static int distinctDevices10mMax(List<GuardTapPoint> taps) {
        List<GuardTapPoint> sorted = sortedByTime(taps);
        int best = 0;
        for (int i = 0; i < sorted.size(); i++) {
            OffsetDateTime limit = sorted.get(i).tappedAt().plus(DEVICE_WINDOW);
            Set<Integer> devices = new HashSet<>();
            for (int j = i; j < sorted.size() && !sorted.get(j).tappedAt().isAfter(limit); j++) {
                devices.add(sorted.get(j).deviceId());
            }
            best = Math.max(best, devices.size());
        }
        return best;
    }

    /** F3: the smallest number of seconds between two consecutive taps; empty with fewer than two taps. Source: de-xuat §4 (F3). */
    public static OptionalLong minInterTapSeconds(List<GuardTapPoint> taps) {
        List<GuardTapPoint> sorted = sortedByTime(taps);
        long best = Long.MAX_VALUE;
        for (int i = 1; i < sorted.size(); i++) {
            best = Math.min(best, Duration.between(sorted.get(i - 1).tappedAt(), sorted.get(i).tappedAt()).getSeconds());
        }
        return best == Long.MAX_VALUE ? OptionalLong.empty() : OptionalLong.of(best);
    }

    /** F4: the highest speed (km/h) needed between two consecutive taps at two different stops; a tap without a stop is skipped. Source: SPECS Q10 (a), Q31 (a). */
    public static OptionalDouble maxImpliedSpeedKmh(List<GuardTapPoint> taps) {
        List<GuardTapPoint> sorted = sortedByTime(taps);
        double best = -1;
        for (int i = 1; i < sorted.size(); i++) {
            GuardTapPoint previous = sorted.get(i - 1);
            GuardTapPoint current = sorted.get(i);
            if (previous.stop() == null || current.stop() == null || previous.stop().stopId() == current.stop().stopId()) {
                continue;
            }
            int distance = ImpliedSpeedCalculator.pairDistanceMetres(previous.stop(), current.stop());
            long seconds = Duration.between(previous.tappedAt(), current.tappedAt()).getSeconds();
            OptionalDouble speed = ImpliedSpeedCalculator.speedKmh(distance, seconds);
            if (speed.isPresent()) {
                best = Math.max(best, speed.getAsDouble());
            }
        }
        return best < 0 ? OptionalDouble.empty() : OptionalDouble.of(best);
    }

    /** F5: the number of pairs of rides whose open times overlap (touching at one instant is not an overlap). Source: de-xuat §4 (F5). */
    public static int overlappingRidePairs(List<GuardRideInterval> rides) {
        int pairs = 0;
        for (int i = 0; i < rides.size(); i++) {
            for (int j = i + 1; j < rides.size(); j++) {
                GuardRideInterval a = rides.get(i);
                GuardRideInterval b = rides.get(j);
                if (a.start().isBefore(b.end()) && b.start().isBefore(a.end())) {
                    pairs++;
                }
            }
        }
        return pairs;
    }

    private static List<GuardTapPoint> sortedByTime(List<GuardTapPoint> taps) {
        return taps.stream().sorted(Comparator.comparing(GuardTapPoint::tappedAt)).toList();
    }
}
