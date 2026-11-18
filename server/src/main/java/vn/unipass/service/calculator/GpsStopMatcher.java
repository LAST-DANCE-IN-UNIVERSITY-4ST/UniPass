package vn.unipass.service.calculator;

import java.util.List;
import java.util.Optional;

/**
 * Picks the stop of a route variant nearest to a GPS fix of an on-vehicle reader. Pure maths: Haversine distance in whole metres
 * (rounded down), the smallest distance wins, a stop farther than the radius is not a match.
 * Source: .vibe/UNI-90/SPECS.md U2 (radius from GPS_STOP_RADIUS_METERS, nearest stop by Haversine).
 */
public final class GpsStopMatcher {

    private static final double EARTH_RADIUS_METRES = 6_371_000.0;

    private GpsStopMatcher() {}

    /** A stop of the variant with its coordinates in degrees. */
    public record Candidate(int stopId, double latitude, double longitude) {}

    /** The nearest candidate within radiusMetres, or empty when the list is empty or every stop is farther. Source: UNI-90 U2. */
    public static Optional<Candidate> nearestStop(double latitude, double longitude, List<Candidate> candidates, int radiusMetres) {
        Candidate best = null;
        int bestMetres = Integer.MAX_VALUE;
        for (Candidate candidate : candidates) {
            int metres = haversineMetres(latitude, longitude, candidate.latitude(), candidate.longitude());
            if (metres <= radiusMetres && metres < bestMetres) {
                best = candidate;
                bestMetres = metres;
            }
        }
        return Optional.ofNullable(best);
    }

    /** Great-circle distance in whole metres, rounded down. Source: UNI-90 U2; SPECS S4 (distance is an integer in metres). */
    public static int haversineMetres(double lat1, double lon1, double lat2, double lon2) {
        double phi1 = Math.toRadians(lat1);
        double phi2 = Math.toRadians(lat2);
        double dPhi = Math.toRadians(lat2 - lat1);
        double dLambda = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                + Math.cos(phi1) * Math.cos(phi2) * Math.sin(dLambda / 2) * Math.sin(dLambda / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return (int) Math.floor(EARTH_RADIUS_METRES * c);
    }
}
