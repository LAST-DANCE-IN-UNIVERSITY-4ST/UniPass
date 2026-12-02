package vn.unipass.domain.guard;

/**
 * A stop where a card tapped, with what the speed rule needs: coordinates (tblStop), the route variant and the cumulative distance on it
 * (tblRouteVariantStop, null when unknown) and the mode. Source: docs/database/02-organization-network.md §4.7, §4.8.
 */
public record GuardStopPoint(
        int stopId,
        double latitude,
        double longitude,
        Integer routeVariantId,
        Integer cumulativeDistanceM,
        GuardMode mode) {
}
