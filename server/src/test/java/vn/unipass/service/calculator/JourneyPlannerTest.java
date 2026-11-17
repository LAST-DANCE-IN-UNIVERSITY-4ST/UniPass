package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerParams;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.PlannerRouteStop;
import vn.unipass.service.calculator.journey.PlannerStop;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;

/**
 * UNI-91 TEST.md U10 to U14 and T67: the round-based search (SPECS 1.4 to 1.6, Q5, Q6, Q15, Q16) and its check against an
 * independent enumeration of every ride sequence (docs/specs/architecture/04 section 10.2).
 * Times: a bus runs 300 m a minute (18 km/h) and the wait at a boarding is 5 minutes (headway 10), so the oracle figures are
 * plain sums of the numbers written next to each case.
 */
class JourneyPlannerTest {

    private static final int WALK = 80;
    private static final PlannerParams TWO_TRANSFERS = new PlannerParams(2, 18, 35, 10, 6);

    private static PlannerStop stop(int id, double lat) {
        return new PlannerStop(id, "S" + id, "Stop " + id, lat, 105.8000);
    }

    private static PlannerRoute bus(int variantId, int... stopIdsAndDistances) {
        // Pairs of (stop id, cumulative metres) written flat to keep the cases short.
        List<PlannerRouteStop> stops = new java.util.ArrayList<>();
        for (int i = 0; i < stopIdsAndDistances.length; i += 2) {
            stops.add(new PlannerRouteStop(stopIdsAndDistances[i], stops.size() + 1, stopIdsAndDistances[i + 1]));
        }
        return new PlannerRoute(variantId, variantId, "R" + variantId, "Route " + variantId, false, stops);
    }

    private static NearbyStop at(int stopId, int metres, int minutes) {
        return new NearbyStop(stopId, "S" + stopId, metres, minutes);
    }

    private static long rides(RawJourney journey) {
        return journey.legs().stream().filter(leg -> leg.kind() == RawLeg.Kind.RIDE).count();
    }

    // ---- U10, U12: transfers -------------------------------------------------

    // Stops 2 and 3 are 199 m apart (0.00179 deg), stops 4 and 5 are 201 m apart (0.00181 deg): on one meridian the distance is the
    // Earth radius times the latitude difference. R1 goes 1-2, R2 goes 3-4, R3 goes 5-6.
    private static JourneyNetwork transferNetwork() {
        List<PlannerStop> stops = List.of(stop(1, 21.0000), stop(2, 21.0100), stop(3, 21.0100 + 0.00179), stop(4, 21.0200),
                stop(5, 21.0200 + 0.00181), stop(6, 21.0300));
        return JourneyNetwork.of(stops, List.of(bus(1, 1, 0, 2, 1000), bus(2, 3, 0, 4, 1200), bus(3, 5, 0, 6, 1000)), 200, WALK);
    }

    @Test
    @DisplayName("U10 Q5: a change between stops 199 m apart is allowed: wait 5 + ride 3 + walk 2 + wait 5 + ride 4 = 19 minutes, 1 transfer")
    void transferWithinTwoHundredMetres() {
        List<RawJourney> found = JourneyPlanner.plan(transferNetwork(), TWO_TRANSFERS, List.of(at(1, 0, 0)), List.of(at(4, 0, 0)));
        assertThat(found).hasSize(1);
        RawJourney journey = found.get(0);
        assertThat(journey.transfers()).isEqualTo(1);
        assertThat(journey.totalMinutes()).isEqualTo(19);
        assertThat(journey.inVehicleMinutes()).isEqualTo(7);
        assertThat(journey.waitMinutes()).isEqualTo(10);
        assertThat(journey.walkMinutes()).isEqualTo(2);
        assertThat(journey.walkMetres()).isEqualTo(199);
    }

    @Test
    @DisplayName("U10 Q5: stops 201 m apart are not linked, so a journey that needs that change is not found")
    void noTransferBeyondTwoHundredMetres() {
        assertThat(JourneyPlanner.plan(transferNetwork(), TWO_TRANSFERS, List.of(at(1, 0, 0)), List.of(at(6, 0, 0)))).isEmpty();
    }

    @Test
    @DisplayName("U12 Q16: with no transfer allowed the journey that needs one is not returned; with one allowed it is")
    void transferLimit() {
        PlannerParams none = new PlannerParams(0, 18, 35, 10, 6);
        PlannerParams one = new PlannerParams(1, 18, 35, 10, 6);
        assertThat(JourneyPlanner.plan(transferNetwork(), none, List.of(at(1, 0, 0)), List.of(at(4, 0, 0)))).isEmpty();
        assertThat(JourneyPlanner.plan(transferNetwork(), one, List.of(at(1, 0, 0)), List.of(at(4, 0, 0)))).hasSize(1);
    }

    // ---- U13, U14: distance on one route variant, direction --------------------

    private static JourneyNetwork oneRoute() {
        return JourneyNetwork.of(List.of(stop(7, 21.0000), stop(8, 21.0100)), List.of(bus(10, 7, 400, 8, 1100)), 200, WALK);
    }

    @Test
    @DisplayName("U13 SPECS 1.6: the ride distance is the difference of the cumulative metres (1,100 - 400 = 700 m), 2 minutes at 300 m a minute")
    void cumulativeDistance() {
        List<RawJourney> found = JourneyPlanner.plan(oneRoute(), TWO_TRANSFERS, List.of(at(7, 0, 0)), List.of(at(8, 0, 0)));
        RawLeg ride = found.get(0).legs().stream().filter(leg -> leg.kind() == RawLeg.Kind.RIDE).findFirst().orElseThrow();
        assertThat(ride.distanceM()).isEqualTo(700);
        assertThat(ride.minutes()).isEqualTo(2);
        assertThat(found.get(0).totalMinutes()).isEqualTo(7); // wait 5 + ride 2
    }

    @Test
    @DisplayName("U14 SPECS 1.6: a route only runs forward, so going from its later stop to its earlier stop finds nothing")
    void noRidingBackwards() {
        assertThat(JourneyPlanner.plan(oneRoute(), TWO_TRANSFERS, List.of(at(8, 0, 0)), List.of(at(7, 0, 0)))).isEmpty();
    }

    // ---- T67: one final walk -------------------------------------------------------

    @Test
    @DisplayName("T67 SPECS 1.5: a walk to the stop beside the alighting stop and the walk from it to the destination are one walk (87 + 328 m = 415 m, 1 + 4 = 5 min)")
    void finalWalksAreOne() {
        // Stop 9 is 87 m (0.00079 deg) from stop 8, where the ride ends; the destination is 328 m from stop 9, which is the only egress stop.
        JourneyNetwork network = JourneyNetwork.of(List.of(stop(7, 21.0000), stop(8, 21.0100), stop(9, 21.0100 + 0.00079)),
                List.of(bus(10, 7, 0, 8, 900)), 200, WALK);
        List<RawJourney> found = JourneyPlanner.plan(network, TWO_TRANSFERS, List.of(at(7, 0, 0)), List.of(at(9, 328, 4)));
        assertThat(found).hasSize(1);
        List<RawLeg> legs = found.get(0).legs();
        RawLeg last = legs.get(legs.size() - 1);
        assertThat(last.kind()).isEqualTo(RawLeg.Kind.WALK_EGRESS);
        assertThat(last.fromStopId()).isEqualTo(8);
        assertThat(last.distanceM()).isEqualTo(415);
        assertThat(last.minutes()).isEqualTo(5);
        assertThat(legs).extracting(RawLeg::kind).doesNotContain(RawLeg.Kind.WALK_TRANSFER);
        assertThat(found.get(0).totalMinutes()).isEqualTo(13); // wait 5 + ride 3 + walk 5
    }

    // ---- U11: the search agrees with an enumeration of every ride sequence ---------

    // Stops 1..6 on one meridian or one parallel; stops 2 and 3 are 166 m apart (0.0015 deg), no other pair is within 200 m.
    private static final List<PlannerStop> GRID = List.of(
            new PlannerStop(1, "S1", "Stop 1", 21.0000, 105.8000), new PlannerStop(2, "S2", "Stop 2", 21.0100, 105.8000),
            new PlannerStop(3, "S3", "Stop 3", 21.0115, 105.8000), new PlannerStop(4, "S4", "Stop 4", 21.0200, 105.8000),
            new PlannerStop(5, "S5", "Stop 5", 21.0200, 105.8100), new PlannerStop(6, "S6", "Stop 6", 21.0300, 105.8100));
    // Cumulative metres are multiples of 300, so a ride takes (metres / 300) whole minutes at 18 km/h.
    private static final int[][][] ROUTES = {
            {{1, 0}, {2, 900}, {4, 2100}}, {{3, 0}, {4, 600}, {5, 1500}}, {{5, 0}, {6, 1200}}, {{2, 0}, {5, 1500}}};
    private static final int WAIT = 5;
    private static final int LINK_MINUTES = 2; // 166 m / 80 = 2.1, rounded to 2

    private static JourneyNetwork grid() {
        List<PlannerRoute> routes = new java.util.ArrayList<>();
        for (int r = 0; r < ROUTES.length; r++) {
            List<PlannerRouteStop> stops = new java.util.ArrayList<>();
            for (int[] pair : ROUTES[r]) {
                stops.add(new PlannerRouteStop(pair[0], stops.size() + 1, pair[1]));
            }
            routes.add(new PlannerRoute(r + 1, r + 1, "R" + (r + 1), "Route", false, stops));
        }
        return JourneyNetwork.of(GRID, routes, 200, WALK);
    }

    /** Every ride sequence up to three rides, written out one by one; the best total minutes for each number of rides. */
    private static Map<Integer, Integer> everySequence() {
        Map<Integer, Integer> best = new HashMap<>();
        walk(2, 2, 0, false, best); // access stop 2, 2 minutes on foot
        walk(1, 0, 0, false, best); // access stop 1, no walk
        return best;
    }

    private static void walk(int stopId, int minutes, int rides, boolean afterRide, Map<Integer, Integer> best) {
        if (rides >= 1) {
            record(stopId, minutes, rides, best);
        }
        if (rides == 3) {
            return;
        }
        board(stopId, minutes, rides, best);
        if (afterRide && stopId == 2) {
            board(3, minutes + LINK_MINUTES, rides, best);
        }
        if (afterRide && stopId == 3) {
            board(2, minutes + LINK_MINUTES, rides, best);
        }
    }

    private static void board(int stopId, int minutes, int rides, Map<Integer, Integer> best) {
        for (int[][] route : ROUTES) {
            for (int i = 0; i < route.length; i++) {
                if (route[i][0] != stopId) {
                    continue;
                }
                for (int j = i + 1; j < route.length; j++) {
                    walk(route[j][0], minutes + WAIT + (route[j][1] - route[i][1]) / 300, rides + 1, true, best);
                }
            }
        }
    }

    // The egress stops are stop 6 (no walk) and stop 5 (3 minutes on foot); the best time over them for this number of rides.
    private static void record(int stopId, int minutes, int rides, Map<Integer, Integer> best) {
        if (stopId == 6) {
            best.merge(rides, minutes, Math::min);
        }
        if (stopId == 5) {
            best.merge(rides, minutes + 3, Math::min);
        }
    }

    @Test
    @DisplayName("U11 docs 04 10.2: for each number of rides the search finds the same fastest time as the enumeration of every ride sequence")
    void agreesWithEnumeration() {
        List<RawJourney> found = JourneyPlanner.plan(grid(), TWO_TRANSFERS, List.of(at(1, 0, 0), at(2, 166, 2)),
                List.of(at(6, 0, 0), at(5, 0, 3)));
        Map<Integer, Integer> fastestByRides = new HashMap<>();
        found.forEach(journey -> fastestByRides.merge((int) rides(journey), journey.totalMinutes(), Math::min));
        assertThat(everySequence()).containsOnlyKeys(1, 2, 3); // the enumeration finds journeys with one, two and three rides
        assertThat(fastestByRides).isEqualTo(everySequence());
    }
}
