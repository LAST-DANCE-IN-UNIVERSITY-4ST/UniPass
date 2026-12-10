package vn.unipass.service.calculator;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import vn.unipass.domain.clearing.StatementRouteTotal;
import vn.unipass.enums.RevenueClass;
import vn.unipass.enums.SettlementDirection;

/**
 * Adds the credit lines of one operator statement per route: boardings (a_i), distance (b_i) and money. Only the five revenue
 * classes (single ride, the two pass classes, free card, Ring 1) count; adjustment, deduction and cash lines do not. A line with no
 * boardings or distance adds 0. A line with no route is kept in its own group so that the money is never dropped. Routes are
 * ordered by route id, a group without a route last. No Spring, no I/O.
 * Source: .vibe/UNI-99-ui/SPECS.md §1C.2, Q11.
 */
public final class StatementRouteTotalCalculator {

    private StatementRouteTotalCalculator() {}

    /** One enriched line of the statement: its route, class, direction, money and the usage the line carries (null when it has none). */
    public record Line(Integer routeId, String routeCode, String routeName, RevenueClass revenueClass, SettlementDirection direction,
            long amountVnd, Integer boardingsCount, Long totalDistanceM) {}

    private static final class Acc {
        String routeCode;
        String routeName;
        int boardings;
        long distanceM;
        long amountVnd;
    }

    /** Totals per route, by route id ascending (SPECS Q11). */
    public static List<StatementRouteTotal> of(List<Line> lines) {
        Map<Integer, Acc> byRoute = new LinkedHashMap<>();
        for (Line line : lines) {
            if (line.direction() != SettlementDirection.CR || !isRevenueClass(line.revenueClass())) {
                continue;
            }
            Acc acc = byRoute.computeIfAbsent(line.routeId(), key -> new Acc());
            if (acc.routeCode == null) {
                acc.routeCode = line.routeCode();
            }
            if (acc.routeName == null) {
                acc.routeName = line.routeName();
            }
            acc.boardings = Math.addExact(acc.boardings, line.boardingsCount() == null ? 0 : line.boardingsCount());
            acc.distanceM = Math.addExact(acc.distanceM, line.totalDistanceM() == null ? 0L : line.totalDistanceM());
            acc.amountVnd = Math.addExact(acc.amountVnd, line.amountVnd());
        }
        return byRoute.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.nullsLast(Comparator.naturalOrder())))
                .map(e -> new StatementRouteTotal(e.getKey(), e.getValue().routeCode, e.getValue().routeName, e.getValue().boardings,
                        e.getValue().distanceM, EvidenceValidator.metresToKm(e.getValue().distanceM), e.getValue().amountVnd))
                .toList();
    }

    private static boolean isRevenueClass(RevenueClass revenueClass) {
        return switch (revenueClass) {
            case SINGLE_RIDE, PASS_DIRECT, PASS_PRORATA, FREE_IMPUTED, RING1_SUBSIDY -> true;
            default -> false;
        };
    }
}
