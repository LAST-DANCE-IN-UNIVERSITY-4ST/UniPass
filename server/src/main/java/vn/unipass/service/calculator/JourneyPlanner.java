package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.unipass.service.calculator.journey.JourneyNetwork;
import vn.unipass.service.calculator.journey.NearbyStop;
import vn.unipass.service.calculator.journey.PlannerParams;
import vn.unipass.service.calculator.journey.PlannerRoute;
import vn.unipass.service.calculator.journey.PlannerRouteStop;
import vn.unipass.service.calculator.journey.RawJourney;
import vn.unipass.service.calculator.journey.RawLeg;
import vn.unipass.service.calculator.journey.StopLink;

/**
 * Round-based search for journeys, one round per vehicle ride (the idea of RAPTOR, Delling, Pajor, Werneck 2015): each round
 * scans every route once, then walks between nearby stops. Times are whole minutes from the moment the passenger leaves the
 * start point: access walk, then at each boarding the wait of half a headway and the ride, transfer walks, egress walk. No
 * fare is computed here. Source: .vibe/UNI-91/SPECS.md §1.4–1.6, Q5, Q6, Q15, Q16; docs/specs/architecture/04 §5.1, §7.3.
 */
public final class JourneyPlanner {

    private static final int NO_PARENT = -1;

    private JourneyPlanner() {}

    /** One label per stop and round: best arrival minute and how it was reached. */
    private record Label(int arrival, Kind kind, int prevStopId, int routeIndex, int fromIndex, int toIndex, int distanceM,
                         int waitMin, int rideMin, int walkM, int walkMin) {
        enum Kind { ACCESS, RIDE, TRANSFER }
    }

    /** The best journey for every ride count from one up to the transfer limit plus one, and every egress stop reached. */
    public static List<RawJourney> plan(JourneyNetwork network, PlannerParams params, List<NearbyStop> access,
                                        List<NearbyStop> egress) {
        int maxRides = params.maxTransfers() + 1;
        List<PlannerRoute> routes = network.routes();
        List<Map<Integer, Label>> atStop = new ArrayList<>();
        List<Map<Integer, Label>> byRide = new ArrayList<>();

        Map<Integer, Label> round0 = new HashMap<>();
        for (NearbyStop stop : access) {
            round0.put(stop.stopId(), new Label(stop.walkMinutes(), Label.Kind.ACCESS, NO_PARENT, NO_PARENT, NO_PARENT,
                    NO_PARENT, stop.metres(), 0, 0, stop.metres(), stop.walkMinutes()));
        }
        atStop.add(round0);
        byRide.add(new HashMap<>());

        for (int k = 1; k <= maxRides; k++) {
            Map<Integer, Label> previous = atStop.get(k - 1);
            Map<Integer, Label> rides = new HashMap<>();
            for (int ri = 0; ri < routes.size(); ri++) {
                scanRoute(routes.get(ri), ri, previous, rides, params);
            }
            Map<Integer, Label> reached = new HashMap<>(rides);
            for (Map.Entry<Integer, Label> entry : rides.entrySet()) {
                int fromStop = entry.getKey();
                for (StopLink link : network.linksFrom(fromStop)) {
                    int arrival = entry.getValue().arrival() + link.walkMinutes();
                    Label existing = reached.get(link.toStopId());
                    if (existing == null || arrival < existing.arrival()) {
                        reached.put(link.toStopId(), new Label(arrival, Label.Kind.TRANSFER, fromStop, NO_PARENT, NO_PARENT,
                                NO_PARENT, link.metres(), 0, 0, link.metres(), link.walkMinutes()));
                    }
                }
            }
            byRide.add(rides);
            atStop.add(reached);
        }

        List<RawJourney> journeys = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int k = 1; k <= maxRides; k++) {
            for (NearbyStop target : egress) {
                Label label = atStop.get(k).get(target.stopId());
                if (label == null) {
                    continue;
                }
                RawJourney journey = build(routes, atStop, byRide, k, target);
                if (seen.add(signature(journey))) {
                    journeys.add(journey);
                }
            }
        }
        return journeys;
    }

    /** Scans one route: for every stop with a label in the previous round, ride on to each later stop (boarding wait + ride). */
    private static void scanRoute(PlannerRoute route, int routeIndex, Map<Integer, Label> previous,
                                  Map<Integer, Label> rides, PlannerParams params) {
        List<PlannerRouteStop> stops = route.stops();
        int speed = route.metro() ? params.metroKmh() : params.busKmh();
        int wait = TravelTimeCalculator.waitMinutes(route.metro() ? params.metroHeadwayMin() : params.busHeadwayMin());
        for (int i = 0; i < stops.size(); i++) {
            Label boardLabel = previous.get(stops.get(i).stopId());
            if (boardLabel == null) {
                continue;
            }
            for (int j = i + 1; j < stops.size(); j++) {
                int distance = stops.get(j).cumulativeDistanceM() - stops.get(i).cumulativeDistanceM();
                if (distance <= 0) {
                    continue;
                }
                int ride = TravelTimeCalculator.rideMinutes(distance, speed);
                int arrival = boardLabel.arrival() + wait + ride;
                Label existing = rides.get(stops.get(j).stopId());
                if (existing == null || arrival < existing.arrival()) {
                    rides.put(stops.get(j).stopId(), new Label(arrival, Label.Kind.RIDE, stops.get(i).stopId(), routeIndex, i, j,
                            distance, wait, ride, 0, 0));
                }
            }
        }
    }

    /** Rebuilds the legs of the journey that ends at the egress stop after k rides, then adds the egress walk. */
    private static RawJourney build(List<PlannerRoute> routes, List<Map<Integer, Label>> atStop,
                                    List<Map<Integer, Label>> byRide, int k, NearbyStop target) {
        List<RawLeg> reversed = new ArrayList<>();
        reversed.add(new RawLeg(RawLeg.Kind.WALK_EGRESS, target.stopId(), RawLeg.POINT, 0, 0, 0, target.metres(),
                target.walkMinutes(), 0));
        int round = k;
        int stopId = target.stopId();
        Label label = atStop.get(round).get(stopId);
        while (true) {
            if (label.kind() == Label.Kind.TRANSFER) {
                reversed.add(new RawLeg(RawLeg.Kind.WALK_TRANSFER, label.prevStopId(), stopId, 0, 0, 0, label.distanceM(),
                        label.walkMin(), 0));
                stopId = label.prevStopId();
                label = byRide.get(round).get(stopId);
            } else if (label.kind() == Label.Kind.RIDE) {
                PlannerRoute route = routes.get(label.routeIndex());
                int fromSeq = route.stops().get(label.fromIndex()).seqNo();
                int toSeq = route.stops().get(label.toIndex()).seqNo();
                reversed.add(new RawLeg(RawLeg.Kind.RIDE, label.prevStopId(), stopId, route.routeVariantId(), fromSeq, toSeq,
                        label.distanceM(), label.rideMin(), label.waitMin()));
                stopId = label.prevStopId();
                round--;
                label = atStop.get(round).get(stopId);
            } else {
                reversed.add(new RawLeg(RawLeg.Kind.WALK_ACCESS, RawLeg.POINT, stopId, 0, 0, 0, label.walkM(),
                        label.walkMin(), 0));
                break;
            }
        }
        Collections.reverse(reversed);
        mergeFinalWalks(reversed);
        int inVehicle = 0;
        int wait = 0;
        int walkMinutes = 0;
        int walkMetres = 0;
        int rides = 0;
        for (RawLeg leg : reversed) {
            if (leg.kind() == RawLeg.Kind.RIDE) {
                inVehicle += leg.minutes();
                wait += leg.waitMinutes();
                rides++;
            } else {
                walkMinutes += leg.minutes();
                walkMetres += leg.distanceM();
            }
        }
        return new RawJourney(List.copyOf(reversed), rides - 1, inVehicle + wait + walkMinutes, inVehicle, wait, walkMinutes,
                walkMetres);
    }

    /**
     * A walk to a stop beside the alighting stop followed at once by the walk from that stop to the destination is one walk from
     * the alighting stop: the two legs are joined into one (distance and minutes added) so the rider sees a single walk.
     * Source: .vibe/UNI-91/SPECS.md §1.5.
     */
    private static void mergeFinalWalks(List<RawLeg> legs) {
        int n = legs.size();
        if (n < 2 || legs.get(n - 2).kind() != RawLeg.Kind.WALK_TRANSFER || legs.get(n - 1).kind() != RawLeg.Kind.WALK_EGRESS) {
            return;
        }
        RawLeg transfer = legs.get(n - 2);
        RawLeg egress = legs.get(n - 1);
        legs.subList(n - 2, n).clear();
        legs.add(new RawLeg(RawLeg.Kind.WALK_EGRESS, transfer.fromStopId(), RawLeg.POINT, 0, 0, 0,
                transfer.distanceM() + egress.distanceM(), transfer.minutes() + egress.minutes(), 0));
    }

    private static String signature(RawJourney journey) {
        StringBuilder sb = new StringBuilder();
        for (RawLeg leg : journey.legs()) {
            sb.append(leg.kind()).append(':').append(leg.fromStopId()).append('>').append(leg.toStopId()).append('@')
                    .append(leg.routeVariantId()).append(';');
        }
        return sb.toString();
    }
}
