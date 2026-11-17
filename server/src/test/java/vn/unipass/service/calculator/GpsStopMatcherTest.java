package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** UNI-90 TEST.md U6 to U8: the stop nearest to the GPS fix of a bus reader (SPECS U2). */
class GpsStopMatcherTest {

    // One degree of latitude is about 111 km, so 0.001 degree is about 111 m: the stops sit a known number of hundred metres apart.
    private static final double LAT = 21.0285;
    private static final double LNG = 105.8542;
    private static final GpsStopMatcher.Candidate FAR = new GpsStopMatcher.Candidate(1, LAT + 0.0009, LNG);
    private static final GpsStopMatcher.Candidate NEAR = new GpsStopMatcher.Candidate(2, LAT + 0.0003, LNG);

    @Test
    @DisplayName("U6 U2: the nearest stop wins, not the first of the list")
    void nearestNotFirst() {
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(FAR, NEAR), 200)).contains(NEAR);
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(NEAR, FAR), 200)).contains(NEAR);
    }

    @Test
    @DisplayName("U7 U2: a stop exactly at the radius is accepted, one metre less is not")
    void radiusBoundary() {
        int metres = GpsStopMatcher.haversineMetres(LAT, LNG, NEAR.latitude(), NEAR.longitude());
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(NEAR), metres)).contains(NEAR);
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(NEAR), metres - 1)).isEmpty();
    }

    @Test
    @DisplayName("U8 U2: an empty stop list, or every stop beyond the radius, gives no stop")
    void noStop() {
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(), 100)).isEmpty();
        assertThat(GpsStopMatcher.nearestStop(LAT, LNG, List.of(FAR), 50)).isEmpty(); // FAR is about 100 m away
    }

    @Test
    @DisplayName("S4: a distance is a whole number of metres, and the same point is 0 m away")
    void wholeMetres() {
        assertThat(GpsStopMatcher.haversineMetres(LAT, LNG, LAT, LNG)).isZero();
        assertThat(GpsStopMatcher.haversineMetres(LAT, LNG, LAT + 0.001, LNG)).isBetween(110, 112);
    }
}
