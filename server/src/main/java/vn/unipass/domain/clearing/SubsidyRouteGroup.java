package vn.unipass.domain.clearing;

/** Finished free rides of one organization and route in a month: boardings, metres and the sum of the DTi weight (FareWeightMilli). */
public record SubsidyRouteGroup(int organizationId, int routeId, int boardings, long distanceM, long weightMilli) {
}
