package vn.unipass.service.calculator.journey;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import vn.unipass.service.calculator.GpsStopMatcher;
import vn.unipass.service.calculator.TravelTimeCalculator;

/**
 * The network the planner reads: stops, route variants and the walking links between stops within the transfer radius.
 * Source: .vibe/UNI-91/SPECS.md §1.4 and Q5.
 */
public final class JourneyNetwork {

    private final Map<Integer, PlannerStop> stops;
    private final List<PlannerRoute> routes;
    private final Map<Integer, List<StopLink>> links;

    private JourneyNetwork(Map<Integer, PlannerStop> stops, List<PlannerRoute> routes, Map<Integer, List<StopLink>> links) {
        this.stops = stops;
        this.routes = routes;
        this.links = links;
    }

    /** Builds the network and links every pair of different stops no farther apart than the transfer radius (SPECS 1.4). */
    public static JourneyNetwork of(List<PlannerStop> stopList, List<PlannerRoute> routeList, int transferRadiusM,
                                    int walkMetresPerMinute) {
        Map<Integer, PlannerStop> stopById = new HashMap<>();
        for (PlannerStop stop : stopList) {
            stopById.put(stop.stopId(), stop);
        }
        Map<Integer, List<StopLink>> linkMap = new HashMap<>();
        for (PlannerStop from : stopList) {
            List<StopLink> own = new ArrayList<>();
            for (PlannerStop to : stopList) {
                if (from.stopId() == to.stopId()) {
                    continue;
                }
                int metres = GpsStopMatcher.haversineMetres(from.latitude(), from.longitude(), to.latitude(), to.longitude());
                if (metres <= transferRadiusM) {
                    own.add(new StopLink(to.stopId(), metres, TravelTimeCalculator.walkMinutes(metres, walkMetresPerMinute)));
                }
            }
            linkMap.put(from.stopId(), own);
        }
        return new JourneyNetwork(stopById, List.copyOf(routeList), linkMap);
    }

    /** The stop with this id, or null when the network does not hold it. */
    public PlannerStop stop(int stopId) {
        return stops.get(stopId);
    }

    public List<PlannerRoute> routes() {
        return routes;
    }

    public List<StopLink> linksFrom(int stopId) {
        return links.getOrDefault(stopId, List.of());
    }

    public PlannerRoute routeOfVariant(int routeVariantId) {
        return routes.stream().filter(r -> r.routeVariantId() == routeVariantId).findFirst().orElseThrow();
    }
}
