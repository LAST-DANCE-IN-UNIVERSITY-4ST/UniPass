package vn.unipass.service.calculator.journey;

/** One stop of a route variant in order, with its cumulative distance in metres. Source: tblRouteVariantStop. */
public record PlannerRouteStop(int stopId, int seqNo, int cumulativeDistanceM) {
}
