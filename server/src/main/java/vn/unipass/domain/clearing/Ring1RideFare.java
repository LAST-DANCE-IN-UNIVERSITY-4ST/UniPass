package vn.unipass.domain.clearing;

/** One finished Ring 1 waived bus ride with the base fare, price per km and metres it was boarded and finished with. */
public record Ring1RideFare(int organizationId, int routeId, Integer baseFareVnd, Integer perKmVnd, Integer distanceM) {
}
