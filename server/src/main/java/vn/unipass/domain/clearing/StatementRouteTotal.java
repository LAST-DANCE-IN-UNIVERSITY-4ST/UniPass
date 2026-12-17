package vn.unipass.domain.clearing;

/**
 * The totals of one route in one operator statement: boardings (a_i), distance (b_i) and the money of the route, in VND (integer).
 * A line without boardings or distance adds 0 to them. Source: .vibe/UNI-99-ui/SPECS.md §1C.2, Q11.
 */
public record StatementRouteTotal(Integer routeId, String routeCode, String routeName, int boardingsCount, long totalDistanceM,
        double totalDistanceKm, long amountVnd) {}
