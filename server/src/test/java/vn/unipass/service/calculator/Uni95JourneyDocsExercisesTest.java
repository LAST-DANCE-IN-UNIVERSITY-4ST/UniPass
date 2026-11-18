package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.enums.FareRoundingMode;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerParams;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.PlannerRouteStop;
import vn.unipass.service.calculator.journey.PlannerStop;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;

/**
 * UNI-95: the exercises of docs/specs/architecture/06 (parts A, B, C, D, G) run against the code of UNI-91. Every expected number
 * is copied from the exercise; a test that fails because the code differs from the docs is a finding for REVIEW.md, never a reason
 * to change the number (.vibe/UNI-95/SPECS.md 1.11). C4 (a missed trip) does not apply: the code uses headways (Q6 A).
 */
class Uni95JourneyDocsExercisesTest {

    private static final int WALK = 80;
    private static final PlannerParams TWO = new PlannerParams(2, 18, 35, 10, 6);

    private static PlannerStop stop(int id, String code, double lat, double lon) {
        return new PlannerStop(id, code, "Stop " + code, lat, lon);
    }

    private static PlannerRoute route(int id, boolean metro, int... stopIdAndMetres) {
        List<PlannerRouteStop> stops = new ArrayList<>();
        for (int i = 0; i < stopIdAndMetres.length; i += 2) {
            stops.add(new PlannerRouteStop(stopIdAndMetres[i], stops.size() + 1, stopIdAndMetres[i + 1]));
        }
        return new PlannerRoute(id, id, "R" + id, "Route " + id, metro, stops);
    }

    private static NearbyStop at(int id) {
        return new NearbyStop(id, "S" + id, 0, 0);
    }

    private static long fare(boolean metro, int metres) {
        return metro ? FareCalculator.fareVnd(8000, 850, metres, FareRoundingMode.NONE, 1)
                : FareCalculator.fareVnd(3000, 450, metres, FareRoundingMode.NONE, 1);
    }

    private static long fareOf(RawJourney journey, JourneyNetwork network) {
        long total = 0;
        for (RawLeg leg : journey.legs()) {
            if (leg.kind() == RawLeg.Kind.RIDE) {
                total += fare(network.routeOfVariant(leg.routeVariantId()).metro(), leg.distanceM());
            }
        }
        return total;
    }

    // ---- Part A: distance and nearest stops ---------------------------------------------------------------------------

    @Test
    @DisplayName("A1 06: same longitude, latitude 21.0300 to 21.0320 is 222 m and 3 minutes on foot")
    void a1() {
        int metres = GpsStopMatcher.haversineMetres(21.0300, 105.8500, 21.0320, 105.8500);
        assertThat(metres).isEqualTo(222);
        assertThat(TravelTimeCalculator.walkMinutes(metres, WALK)).isEqualTo(3);
    }

    @Test
    @DisplayName("A2 06: (21.0285; 105.8542) to (21.0245; 105.8412) is 1,421 m and 18 minutes on foot")
    void a2() {
        int metres = GpsStopMatcher.haversineMetres(21.0285, 105.8542, 21.0245, 105.8412);
        assertThat(metres).isEqualTo(1421);
        assertThat(TravelTimeCalculator.walkMinutes(metres, WALK)).isEqualTo(18);
    }

    private static List<PlannerStop> nine() {
        double[][] p = {{21.030809, 105.850578}, {21.031079, 105.848555}, {21.029460, 105.852023}, {21.028201, 105.847688},
                {21.032338, 105.852890}, {21.033417, 105.849133}, {21.027752, 105.853180}, {21.027752, 105.846339},
                {21.032068, 105.854047}};
        List<PlannerStop> stops = new ArrayList<>();
        for (int i = 0; i < p.length; i++) {
            stops.add(stop(i + 1, "S" + (i + 1), p[i][0], p[i][1]));
        }
        return stops;
    }

    @Test
    @DisplayName("A3 06: nine stops around O, 500 m: seven nearest S1 S2 S3 S4 S6 S5 S7 at 108 192 218 312 390 397 414 m and 1 2 3 4 5 5 5 min")
    void a3() {
        List<NearbyStop> found = NearbyStopFinder.find(21.0300, 105.8500, nine(), 500, 1000, 7, WALK);
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("S1", "S2", "S3", "S4", "S6", "S5", "S7");
        assertThat(found).extracting(NearbyStop::metres).containsExactly(108, 192, 218, 312, 390, 397, 414);
        assertThat(found).extracting(NearbyStop::walkMinutes).containsExactly(1, 2, 3, 4, 5, 5, 5);
    }

    @Test
    @DisplayName("A4 06: nothing within 500 m, so the 1,000 m scan finds T1 (600 m, 8 min) and T2 (728 m, 9 min), not T3 or T4")
    void a4() {
        List<PlannerStop> stops = List.of(stop(1, "T1", 21.032698, 105.855010), stop(2, "T2", 21.031799, 105.843256),
                stop(3, "T3", 21.034497, 105.858671), stop(4, "T4", 21.030000, 105.861562));
        List<NearbyStop> found = NearbyStopFinder.find(21.0300, 105.8500, stops, 500, 1000, 7, WALK);
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("T1", "T2");
        assertThat(found).extracting(NearbyStop::metres).containsExactly(600, 728);
        assertThat(found).extracting(NearbyStop::walkMinutes).containsExactly(8, 9);
    }

    @Test
    @DisplayName("A5 06: two stops at the same distance are ordered by stop code, B07 before B12")
    void a5() {
        List<PlannerStop> stops = List.of(stop(1, "B12", 21.0300, 105.8530), stop(2, "B07", 21.0300, 105.8470));
        List<NearbyStop> found = NearbyStopFinder.find(21.0300, 105.8500, stops, 500, 1000, 7, WALK);
        assertThat(found).extracting(NearbyStop::metres).containsOnly(found.get(0).metres());
        assertThat(found).extracting(NearbyStop::stopCode).containsExactly("B07", "B12");
    }

    @Test
    @DisplayName("A6 06: a stop 500.38 m away is inside the 500 m radius (the distance is whole metres before the comparison)")
    void a6() {
        // 0.0045 deg of latitude is 500.377 m on a sphere of 6,371,000 m.
        List<PlannerStop> stops = List.of(stop(1, "E1", 21.0345, 105.8500));
        List<NearbyStop> found = NearbyStopFinder.find(21.0300, 105.8500, stops, 500, 1000, 7, WALK);
        assertThat(found).hasSize(1);
        assertThat(found.get(0).metres()).isLessThanOrEqualTo(500);
    }

    // ---- Part B: fare -------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("B1 06: bus 3,000 m is 4,350 VND")
    void b1() {
        assertThat(fare(false, 3000)).isEqualTo(4350);
    }

    @Test
    @DisplayName("B2 06: metro 8,000 m is 14,800 VND")
    void b2() {
        assertThat(fare(true, 8000)).isEqualTo(14800);
    }

    @Test
    @DisplayName("B3 06, CLAUDE.md: metro 2A 700 m is 8,595 and 12,500 m is 18,625")
    void b3() {
        assertThat(fare(true, 700)).isEqualTo(8595);
        assertThat(fare(true, 12500)).isEqualTo(18625);
    }

    @Test
    @DisplayName("B4 06: bus 2,345 m paid by wallet is 4,055 (the part below one VND is cut)")
    void b4() {
        assertThat(fare(false, 2345)).isEqualTo(4055);
    }

    @Test
    @DisplayName("B5 06, CLAUDE.md: bus 1 km is 3,450 electronic and 4,000 cash")
    void b5() {
        assertThat(fare(false, 1000)).isEqualTo(3450);
        assertThat(FareCalculator.fareVnd(3000, 450, 1000, FareRoundingMode.CEIL, 1000)).isEqualTo(4000);
    }

    @Test
    @DisplayName("B6 06: bus 3,000 m + metro 8,000 m is 19,150 with no through-fare discount")
    void b6() {
        assertThat(fare(false, 3000) + fare(true, 8000)).isEqualTo(19150);
    }

    // ---- Part C, G: the network of C1 --------------------------------------------------------------------------------

    // Stops A B C D far apart so no walking link exists. R1 bus A-B 3,000 m, B-C 2,000 m; R2 metro B-D 8,000 m; R3 bus A-D 9,000 m.
    private static JourneyNetwork c1Network() {
        List<PlannerStop> stops = List.of(stop(1, "A", 21.00, 105.8), stop(2, "B", 21.05, 105.8), stop(3, "C", 21.10, 105.8),
                stop(4, "D", 21.15, 105.8));
        return JourneyNetwork.of(stops, List.of(route(1, false, 1, 0, 2, 3000, 3, 5000), route(2, true, 2, 0, 4, 8000),
                route(3, false, 1, 0, 4, 9000)), 200, WALK);
    }

    @Test
    @DisplayName("C1 G1 D3 06: A to D finds J1 (bus 3,000 m then metro 8,000 m: fare 19,150, 1 transfer) and J2 (bus 9,000 m: fare 7,050, 0 transfers); both survive the Pareto filter")
    void c1() {
        JourneyNetwork network = c1Network();
        List<RawJourney> found = JourneyPlanner.plan(network, TWO, List.of(at(1)), List.of(at(4)));
        assertThat(found).hasSize(2);
        RawJourney j1 = found.stream().filter(j -> j.transfers() == 1).findFirst().orElseThrow();
        RawJourney j2 = found.stream().filter(j -> j.transfers() == 0).findFirst().orElseThrow();
        assertThat(fareOf(j1, network)).isEqualTo(19150);
        assertThat(fareOf(j2, network)).isEqualTo(7050);
        List<RawJourney> kept = JourneyParetoFilter.filter(found, RawJourney::totalMinutes, j -> fareOf(j, network),
                RawJourney::transfers);
        assertThat(kept).hasSize(2);
    }

    @Test
    @DisplayName("C2 06: a 300 m walk between two stops is 4 minutes and is not counted as a ride (radius 300 m so the link exists)")
    void c2() {
        List<PlannerStop> stops = List.of(stop(1, "S", 21.000, 105.8), stop(2, "X", 21.050, 105.8), stop(3, "Y", 21.0527, 105.8),
                stop(4, "T", 21.100, 105.8));
        // X and Y are 0.0027 deg apart, 300 m.
        JourneyNetwork network = JourneyNetwork.of(stops, List.of(route(1, false, 1, 0, 2, 1000), route(2, false, 3, 0, 4, 1000)),
                300, WALK);
        List<RawJourney> found = JourneyPlanner.plan(network, TWO, List.of(at(1)), List.of(at(4)));
        assertThat(found).hasSize(1);
        RawJourney journey = found.get(0);
        assertThat(journey.transfers()).isEqualTo(1);
        assertThat(journey.legs()).filteredOn(l -> l.kind() == RawLeg.Kind.WALK_TRANSFER).singleElement()
                .satisfies(l -> {
                    assertThat(l.distanceM()).isEqualTo(300);
                    assertThat(l.minutes()).isEqualTo(4);
                });
    }

    @Test
    @DisplayName("C2 vs Q5 of UNI-91: the same 300 m link is NOT built at the configured radius of 200 m, so the C2 journey is not found")
    void c2AtConfiguredRadius() {
        List<PlannerStop> stops = List.of(stop(1, "S", 21.000, 105.8), stop(2, "X", 21.050, 105.8), stop(3, "Y", 21.0527, 105.8),
                stop(4, "T", 21.100, 105.8));
        JourneyNetwork network = JourneyNetwork.of(stops, List.of(route(1, false, 1, 0, 2, 1000), route(2, false, 3, 0, 4, 1000)),
                200, WALK);
        assertThat(JourneyPlanner.plan(network, TWO, List.of(at(1)), List.of(at(4)))).isEmpty();
    }

    @org.junit.jupiter.params.ParameterizedTest(name = "C3 06: maxTransfers {0}")
    @org.junit.jupiter.params.provider.ValueSource(ints = {2, 1, 0})
    void c3(int allowed) {
        List<PlannerStop> stops = List.of(stop(1, "A", 21.00, 105.8), stop(2, "B", 21.05, 105.8), stop(3, "C", 21.10, 105.8),
                stop(4, "D", 21.15, 105.8));
        JourneyNetwork network = JourneyNetwork.of(stops, List.of(route(1, false, 1, 0, 2, 1000), route(2, false, 2, 0, 3, 1000),
                route(3, false, 3, 0, 4, 1000), route(4, false, 1, 0, 4, 6000)), 200, WALK);
        PlannerParams params = new PlannerParams(allowed, 18, 35, 10, 6);
        Set<Integer> transfers = new TreeSet<>();
        JourneyPlanner.plan(network, params, List.of(at(1)), List.of(at(4))).forEach(j -> transfers.add(j.transfers()));
        assertThat(transfers).isEqualTo(allowed == 2 ? Set.of(0, 2) : Set.of(0));
    }

    @Test
    @DisplayName("F1 finding: two end stops reached by the same ride; the direct one (2 min walk) must not be dropped for the other one reached by a link plus a walk (1 + 3 min)")
    void sameAlightingStopTwoEndStops() {
        // B and C are 0.0009 deg apart (100 m), linked. One bus A to B, 1,000 m: wait 5 + ride 3 = 8 minutes.
        List<PlannerStop> stops = List.of(stop(1, "A", 21.0000, 105.8), stop(2, "B", 21.0500, 105.8), stop(3, "C", 21.0509, 105.8));
        JourneyNetwork network = JourneyNetwork.of(stops, List.of(route(1, false, 1, 0, 2, 1000)), 200, WALK);
        List<RawJourney> found = JourneyPlanner.plan(network, new PlannerParams(0, 18, 35, 10, 6), List.of(at(1)),
                List.of(new NearbyStop(3, "S3", 240, 3), new NearbyStop(2, "S2", 160, 2)));
        assertThat(found).extracting(RawJourney::totalMinutes).contains(10);
    }

    // ---- Part D: Pareto -----------------------------------------------------------------------------------------------

    private record P(String name, int minutes, long fare, int transfers) {
    }

    private static List<P> seven() {
        return List.of(new P("P1", 30, 12000, 0), new P("P2", 25, 18000, 1), new P("P3", 25, 18000, 1),
                new P("P4", 40, 9000, 0), new P("P5", 28, 15000, 2), new P("P6", 25, 20000, 1), new P("P7", 45, 9000, 0));
    }

    @Test
    @DisplayName("D1 06: P6 and P7 are beaten and dropped; P1, P4, P5 kept; P2 kept and P3 (same three numbers) merged into it (Q5 A)")
    void d1() {
        List<P> kept = JourneyParetoFilter.filter(seven(), P::minutes, P::fare, P::transfers);
        assertThat(kept).extracting(P::name).containsExactly("P1", "P2", "P4", "P5");
    }

    @Test
    @DisplayName("D2 06 vs UNI-91 1.14 (Q5 A): two identical journeys keep one")
    void d2() {
        List<P> two = List.of(new P("P2", 25, 18000, 1), new P("P3", 25, 18000, 1));
        assertThat(JourneyParetoFilter.filter(two, P::minutes, P::fare, P::transfers)).extracting(P::name).containsExactly("P2");
    }
}
