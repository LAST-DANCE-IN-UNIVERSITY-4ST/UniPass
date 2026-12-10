package vn.unipass.service.calculator;

import java.util.OptionalDouble;
import vn.unipass.domain.guard.GuardStopPoint;

/** Pure formulas for the speed a card would need between two taps. Source: .vibe/UNI-97/SPECS.md Q31 (a), Q10 (a). */
public final class ImpliedSpeedCalculator {

    private ImpliedSpeedCalculator() {
    }

    /** Distance in whole metres between two stops: along the route when both are on the same variant, else straight line (Haversine). Source: SPECS Q31 (a). */
    public static int pairDistanceMetres(GuardStopPoint a, GuardStopPoint b) {
        boolean sameVariant = a.routeVariantId() != null && a.routeVariantId().equals(b.routeVariantId())
                && a.cumulativeDistanceM() != null && b.cumulativeDistanceM() != null;
        if (sameVariant) {
            return Math.abs(a.cumulativeDistanceM() - b.cumulativeDistanceM());
        }
        return GpsStopMatcher.haversineMetres(a.latitude(), a.longitude(), b.latitude(), b.longitude());
    }

    /** Speed in km/h to cover the distance in the seconds between two taps; empty when there is no positive time gap. Source: SPECS Q10 (a), Q31 (a). */
    public static OptionalDouble speedKmh(int distanceMetres, long seconds) {
        if (seconds <= 0 || distanceMetres < 0) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of((double) distanceMetres / seconds * 3.6);
    }

    /** Fewest seconds a ride of this length takes at the ceiling speed. Source: SPECS Q5 (a), Q32; docs de-xuat §4.1. */
    public static double minTravelSeconds(int distanceMetres, int ceilingKmh) {
        return distanceMetres / (ceilingKmh / 3.6);
    }
}
