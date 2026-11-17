package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerStop;

/**
 * UNI-91 TEST.md U1 and U5 to U9: stops near a point, 500 m then 1,000 m, at most seven, nearest first (SPECS 1.2, Q9, Q23).
 * The stops sit north or south of the point on one meridian, where the distance is the Earth radius (6,371,000 m) times the
 * latitude difference in radians. The metres in the oracle (TEST.md) are that arithmetic, not read back from the code.
 */
class NearbyStopFinderTest {

    private static final double LAT = 21.0000;
    private static final double LON = 105.8000;

    private static PlannerStop stop(int id, String code, double deltaLat) {
        return new PlannerStop(id, code, "Stop " + code, LAT + deltaLat, LON);
    }

    private static List<NearbyStop> find(List<PlannerStop> stops) {
        return NearbyStopFinder.find(LAT, LON, stops, 500, 1000, 7, 80);
    }

    @Test
    @DisplayName("U1 Q23: the distance is the whole metres of 6,371,000 m x the latitude difference (0.0045 deg = 500 m, 0.0046 = 511 m, 0.0090 = 1,000 m)")
    void haversineOnAMeridian() {
        assertThat(GpsStopMatcher.haversineMetres(LAT, LON, LAT + 0.0045, LON)).isEqualTo(500);
        assertThat(GpsStopMatcher.haversineMetres(LAT, LON, LAT + 0.0046, LON)).isEqualTo(511);
        assertThat(GpsStopMatcher.haversineMetres(LAT, LON, LAT + 0.0090, LON)).isEqualTo(1000);
    }

    @Test
    @DisplayName("U5 Q9: stops within 500 m come nearest first, with metres and walking minutes (111, 222, 333, 444 m = 1, 3, 4, 6 min)")
    void nearestFirst() {
        List<NearbyStop> found = find(List.of(stop(4, "D1", 0.0040), stop(2, "B1", 0.0020), stop(1, "A1", 0.0010), stop(3, "C1", 0.0030)));
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("A1", "B1", "C1", "D1");
        assertThat(found).extracting(NearbyStop::metres).containsExactly(111, 222, 333, 444);
        assertThat(found).extracting(NearbyStop::walkMinutes).containsExactly(1, 3, 4, 6);
    }

    @Test
    @DisplayName("U6 Q9: at most seven stops, the nearest seven")
    void atMostSeven() {
        // Eight stops from 55 m to 445 m north of the point; S8 is the farthest.
        List<PlannerStop> stops = List.of(stop(1, "S1", 0.0005), stop(2, "S2", 0.0010), stop(3, "S3", 0.0015), stop(4, "S4", 0.0020),
                stop(5, "S5", 0.0025), stop(6, "S6", 0.0030), stop(7, "S7", 0.0035), stop(8, "S8", 0.0040));
        List<NearbyStop> found = find(stops);
        assertThat(found).hasSize(7);
        assertThat(found).extracting(NearbyStop::stopCode).doesNotContain("S8");
    }

    @Test
    @DisplayName("U7 Q9: two stops at the same distance are ordered by stop code")
    void tieByCode() {
        // One north and one south of the point at the same 222 m; the list order must not decide.
        List<NearbyStop> found = find(List.of(stop(2, "B1", 0.0020), stop(1, "A1", -0.0020)));
        assertThat(found).extracting(NearbyStop::metres).containsExactly(222, 222);
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("A1", "B1");
    }

    @Test
    @DisplayName("U8 Q9: no stop within 500 m, one at 989 m: the 1,000 m search is used")
    void widerSearchWhenNoneNear() {
        List<NearbyStop> found = find(List.of(stop(1, "A1", 0.0089)));
        assertThat(found).extracting(NearbyStop::metres).containsExactly(989);
        assertThat(found).extracting(NearbyStop::walkMinutes).containsExactly(12); // 12.36
    }

    @Test
    @DisplayName("U9 Q9: a stop at exactly 1,000 m counts, one at 1,011 m does not")
    void outerRadiusBoundary() {
        assertThat(find(List.of(stop(1, "A1", 0.0090)))).extracting(NearbyStop::metres).containsExactly(1000);
        assertThat(find(List.of(stop(1, "A1", 0.0091)))).isEmpty();
    }

    @Test
    @DisplayName("a stop within 500 m keeps the wider search from adding farther stops")
    void nearStopsStopTheWiderSearch() {
        List<NearbyStop> found = find(List.of(stop(1, "A1", 0.0010), stop(2, "B1", 0.0080)));
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("A1");
    }
}
