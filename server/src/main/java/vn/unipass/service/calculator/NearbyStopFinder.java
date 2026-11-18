package vn.unipass.service.calculator;

import java.util.Comparator;
import java.util.List;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerStop;

/**
 * Finds the stops near a point: first within the first radius, and only when none is found within the wider radius; at most
 * the configured number, nearest first, equal distances by stop code. Source: .vibe/UNI-91/SPECS.md §1.2, Q9.
 */
public final class NearbyStopFinder {

    private NearbyStopFinder() {}

    /** Nearest stops around a point, 500 m then 1,000 m, at most seven, ordered by metres then stop code (SPECS Q9). */
    public static List<NearbyStop> find(double latitude, double longitude, List<PlannerStop> stops, int firstRadiusM,
                                        int secondRadiusM, int maxStops, int walkMetresPerMinute) {
        List<NearbyStop> all = stops.stream()
                .map(stop -> {
                    int metres = GpsStopMatcher.haversineMetres(latitude, longitude, stop.latitude(), stop.longitude());
                    return new NearbyStop(stop.stopId(), stop.stopCode(), metres,
                            TravelTimeCalculator.walkMinutes(metres, walkMetresPerMinute));
                })
                .sorted(Comparator.comparingInt(NearbyStop::metres).thenComparing(NearbyStop::stopCode))
                .toList();
        List<NearbyStop> within = all.stream().filter(s -> s.metres() <= firstRadiusM).limit(maxStops).toList();
        if (!within.isEmpty()) {
            return within;
        }
        return all.stream().filter(s -> s.metres() <= secondRadiusM).limit(maxStops).toList();
    }
}
