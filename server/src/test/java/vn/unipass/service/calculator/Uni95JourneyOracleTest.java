package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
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
import vn.unipass.service.calculator.journey.StopLink;

/**
 * UNI-95 G2, G3: the planner of UNI-91 against a test-only enumeration of every ride sequence on 300 random small networks
 * (docs/specs/architecture/06 section 8, 04 section 10.2; .vibe/UNI-95/SPECS.md Q4 B). Seeds are fixed (95000 + n).
 * G2 compares what the docs compare: the fastest total minutes for each number of rides.
 * G3 adds the fare as a third count, as UNI-91 SPECS 1.14 does; a gap there is a finding for REVIEW.md, not a failed test.
 */
class Uni95JourneyOracleTest {

    private static final int NETWORKS = 300;
    private static final int WALK = 80;
    private static final int MAX_RIDES = 4;

    /** One random network and the points of one query. */
    private record Case(int seed, List<PlannerStop> stops, List<PlannerRoute> routes, List<NearbyStop> access,
                         List<NearbyStop> egress, JourneyNetwork network) {
    }

    /** A journey summarised by the three counts. */
    private record Triple(int minutes, long fare, int transfers) {
    }

    private static Case generate(int n) {
        Random r = new Random(95_000L + n);
        int stopCount = 6 + r.nextInt(3);
        List<PlannerStop> stops = new ArrayList<>();
        for (int i = 1; i <= stopCount; i++) {
            double lat = 21.0 + 0.012 * r.nextInt(5) + 0.0005 * r.nextInt(4);
            double lon = 105.8 + 0.012 * r.nextInt(5) + 0.0005 * r.nextInt(4);
            stops.add(new PlannerStop(i, "S" + i, "Stop " + i, lat, lon));
        }
        int routeCount = 3 + r.nextInt(2);
        List<PlannerRoute> routes = new ArrayList<>();
        for (int k = 1; k <= routeCount; k++) {
            List<Integer> ids = new ArrayList<>();
            for (PlannerStop s : stops) {
                ids.add(s.stopId());
            }
            Collections.shuffle(ids, r);
            int length = 2 + r.nextInt(3);
            List<PlannerRouteStop> routeStops = new ArrayList<>();
            int metres = 0;
            for (int i = 0; i < length; i++) {
                routeStops.add(new PlannerRouteStop(ids.get(i), i + 1, metres));
                metres += 100 * (3 + r.nextInt(30));
            }
            routes.add(new PlannerRoute(k, k, "R" + k, "Route " + k, r.nextBoolean(), routeStops));
        }
        List<NearbyStop> access = around(stops, r);
        List<NearbyStop> egress = around(stops, r);
        return new Case(n, stops, routes, access, egress, JourneyNetwork.of(stops, routes, 200, WALK));
    }

    // A point near a random stop (up to 0.004 degrees away); its stops are found as the product does, 500 m then 1,000 m, at most 7.
    private static List<NearbyStop> around(List<PlannerStop> stops, Random r) {
        PlannerStop base = stops.get(r.nextInt(stops.size()));
        double lat = base.latitude() + 0.001 * r.nextInt(5) - 0.002;
        double lon = base.longitude() + 0.001 * r.nextInt(5) - 0.002;
        return NearbyStopFinder.find(lat, lon, stops, 500, 1000, 7, WALK);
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

    // ---- The enumeration: every ride sequence, written out one by one ---------------------------------------------------

    /** Everything the enumeration finds for one network: fastest minutes by number of rides, and every triple with its rides. */
    private record Oracle(Map<Integer, Integer> fastestByRides, Map<Integer, Set<Triple>> triplesByRides) {
    }

    private static Oracle enumerate(Case c) {
        Oracle oracle = new Oracle(new HashMap<>(), new HashMap<>());
        for (NearbyStop start : c.access()) {
            board(c, oracle, start.stopId(), start.walkMinutes(), 0L, 0, 0);
        }
        return oracle;
    }

    // Boards every route that serves the stop at or after position i, rides to every later stop, then walks at most one link.
    private static void board(Case c, Oracle oracle, int stopId, int minutes, long fare, int rides, int unused) {
        if (rides == MAX_RIDES) {
            return;
        }
        for (PlannerRoute route : c.routes()) {
            int wait = TravelTimeCalculator.waitMinutes(route.metro() ? 6 : 10);
            int speed = route.metro() ? 35 : 18;
            for (int i = 0; i < route.stops().size(); i++) {
                if (route.stops().get(i).stopId() != stopId) {
                    continue;
                }
                for (int j = i + 1; j < route.stops().size(); j++) {
                    int metres = route.stops().get(j).cumulativeDistanceM() - route.stops().get(i).cumulativeDistanceM();
                    int arrive = minutes + wait + TravelTimeCalculator.rideMinutes(metres, speed);
                    long newFare = fare + fare(route.metro(), metres);
                    int toStop = route.stops().get(j).stopId();
                    arrived(c, oracle, toStop, arrive, newFare, rides + 1);
                    for (StopLink link : c.network().linksFrom(toStop)) {
                        arrived(c, oracle, link.toStopId(), arrive + link.walkMinutes(), newFare, rides + 1);
                    }
                }
            }
        }
    }

    // A position after a ride (or after the one walk that may follow it): it may be a journey end, and a place to board again.
    private static void arrived(Case c, Oracle oracle, int stopId, int minutes, long fare, int rides) {
        for (NearbyStop end : c.egress()) {
            if (end.stopId() == stopId) {
                int total = minutes + end.walkMinutes();
                oracle.fastestByRides().merge(rides, total, Math::min);
                oracle.triplesByRides().computeIfAbsent(rides, k -> new HashSet<>()).add(new Triple(total, fare, rides - 1));
            }
        }
        board(c, oracle, stopId, minutes, fare, rides, 0);
    }

    private static Set<Triple> nonDominated(Set<Triple> triples) {
        Set<Triple> kept = new HashSet<>();
        for (Triple t : triples) {
            boolean beaten = false;
            for (Triple o : triples) {
                boolean notWorse = o.minutes() <= t.minutes() && o.fare() <= t.fare() && o.transfers() <= t.transfers();
                boolean better = o.minutes() < t.minutes() || o.fare() < t.fare() || o.transfers() < t.transfers();
                beaten |= notWorse && better;
            }
            if (!beaten) {
                kept.add(t);
            }
        }
        return kept;
    }

    private static String describe(Case c) {
        StringBuilder sb = new StringBuilder("  stops:");
        for (PlannerStop s : c.stops()) {
            sb.append(String.format(" S%d(%.4f,%.4f)", s.stopId(), s.latitude(), s.longitude()));
        }
        for (PlannerRoute r : c.routes()) {
            sb.append("\n  ").append(r.metro() ? "metro " : "bus ").append(r.routeCode()).append(':');
            for (PlannerRouteStop s : r.stops()) {
                sb.append(" S").append(s.stopId()).append('@').append(s.cumulativeDistanceM());
            }
        }
        sb.append("\n  access:");
        c.access().forEach(a -> sb.append(" S").append(a.stopId()).append('+').append(a.walkMinutes()).append("min"));
        sb.append("  egress:");
        c.egress().forEach(a -> sb.append(" S").append(a.stopId()).append('+').append(a.walkMinutes()).append("min"));
        return sb.toString();
    }

    @Test
    @DisplayName("G2 06 section 8: on 300 random networks the planner finds the same fastest minutes as the enumeration for every number of rides, maxTransfers 0 to 3")
    void sameFastestMinutesForEveryNumberOfRides() {
        List<String> mismatches = new ArrayList<>();
        int networksWithJourney = 0;
        for (int n = 0; n < NETWORKS; n++) {
            Case c = generate(n);
            Oracle oracle = enumerate(c);
            if (!oracle.fastestByRides().isEmpty()) {
                networksWithJourney++;
            }
            for (int maxTransfers = 0; maxTransfers <= 3; maxTransfers++) {
                PlannerParams params = new PlannerParams(maxTransfers, 18, 35, 10, 6);
                Map<Integer, Integer> planned = new HashMap<>();
                for (RawJourney j : JourneyPlanner.plan(c.network(), params, c.access(), c.egress())) {
                    planned.merge(j.transfers() + 1, j.totalMinutes(), Math::min);
                }
                Map<Integer, Integer> expected = new HashMap<>();
                int limit = maxTransfers + 1;
                oracle.fastestByRides().forEach((rides, minutes) -> {
                    if (rides <= limit) {
                        expected.put(rides, minutes);
                    }
                });
                if (!planned.equals(expected)) {
                    mismatches.add("seed " + (95_000 + n) + " maxTransfers " + maxTransfers + ": planner " + planned
                            + " enumeration " + expected);
                }
            }
        }
        System.out.println("UNI95-G2 networks=" + NETWORKS + " withAJourney=" + networksWithJourney + " mismatches=" + mismatches.size());
        mismatches.stream().limit(5).forEach(m -> System.out.println("UNI95-G2 MISMATCH " + m));
        assertThat(networksWithJourney).isGreaterThan(NETWORKS / 3);
        assertThat(mismatches).isEmpty();
    }

    @Test
    @DisplayName("G3 UNI-91 1.14: every journey the planner returns exists in the enumeration; networks where the planner misses a fare-wise non-dominated journey are counted and printed")
    void soundnessAndFareCompleteness() {
        int[] missingNetworks = new int[4];
        int[] comparedNetworks = new int[4];
        int unsound = 0;
        List<String> examples = new ArrayList<>();
        for (int n = 0; n < NETWORKS; n++) {
            Case c = generate(n);
            Oracle oracle = enumerate(c);
            for (int maxTransfers = 0; maxTransfers <= 3; maxTransfers++) {
                PlannerParams params = new PlannerParams(maxTransfers, 18, 35, 10, 6);
                Set<Triple> planned = new TreeSet<>(java.util.Comparator.comparingInt(Triple::minutes)
                        .thenComparingLong(Triple::fare).thenComparingInt(Triple::transfers));
                for (RawJourney j : JourneyPlanner.plan(c.network(), params, c.access(), c.egress())) {
                    planned.add(new Triple(j.totalMinutes(), fareOf(j, c.network()), j.transfers()));
                }
                Set<Triple> all = new HashSet<>();
                for (int rides = 1; rides <= maxTransfers + 1; rides++) {
                    all.addAll(oracle.triplesByRides().getOrDefault(rides, Set.of()));
                }
                if (all.isEmpty()) {
                    continue;
                }
                comparedNetworks[maxTransfers]++;
                if (!all.containsAll(planned)) {
                    unsound++;
                }
                Set<Triple> wanted = nonDominated(all);
                Set<Triple> got = nonDominated(new HashSet<>(planned));
                Set<Triple> missing = new HashSet<>(wanted);
                missing.removeAll(got);
                if (!missing.isEmpty()) {
                    missingNetworks[maxTransfers]++;
                    if (maxTransfers == 2 && examples.size() < 3) {
                        examples.add("seed " + (95_000 + n) + "\n" + describe(c) + "\n  planner Pareto: " + got
                                + "\n  enumeration Pareto: " + wanted + "\n  missing: " + missing);
                    }
                }
            }
        }
        for (int m = 0; m <= 3; m++) {
            System.out.println("UNI95-G3 maxTransfers=" + m + " networksCompared=" + comparedNetworks[m]
                    + " networksMissingAParetoJourney=" + missingNetworks[m]);
        }
        examples.forEach(e -> System.out.println("UNI95-G3 EXAMPLE " + e));
        assertThat(unsound).as("a planner journey that does not exist in the enumeration").isZero();
    }
}
