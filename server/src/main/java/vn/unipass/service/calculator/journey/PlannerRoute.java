package vn.unipass.service.calculator.journey;

import java.util.List;

/** A route variant: one direction of a route with its ordered stops. The metro flag picks speed and headway. */
public record PlannerRoute(int routeVariantId, int routeId, String routeCode, String routeName, boolean metro,
                           List<PlannerRouteStop> stops) {
}
