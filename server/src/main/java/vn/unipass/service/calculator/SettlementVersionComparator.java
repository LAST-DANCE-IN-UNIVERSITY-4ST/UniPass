package vn.unipass.service.calculator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import vn.unipass.enums.RevenueClass;

/**
 * Compares the lines of two versions of one run: for each organization, route and revenue class, the amount in each
 * version and the difference (later minus earlier), in integer VND. A subtraction only: no split, no rounding. Source:
 * docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 5 (B), §8.3; .vibe/UNI-73/SPECS.md B18, Q8.
 */
public final class SettlementVersionComparator {

    private SettlementVersionComparator() {}

    /** One line of a version, reduced to what the comparison needs. */
    public record VersionLine(int organizationId, Integer routeId, RevenueClass revenueClass, long amountVnd) {}

    /** One organization, route and revenue class in both versions. A missing side counts as 0. */
    public record LineDelta(int organizationId, Integer routeId, RevenueClass revenueClass,
            long fromAmountVnd, long toAmountVnd, long deltaVnd) {}

    /** One organization: its lines and the totals of both versions. */
    public record OrganizationDelta(int organizationId, long fromTotalVnd, long toTotalVnd, long deltaVnd,
            List<LineDelta> lines) {}

    private record Key(int organizationId, int routeId, RevenueClass revenueClass) {}

    private static final Comparator<Key> KEY_ORDER = Comparator
            .comparingInt(Key::organizationId)
            .thenComparingInt(Key::routeId)
            .thenComparing(Key::revenueClass);

    /** Groups both versions by organization, route and revenue class and subtracts. Source: QT §13.1 mục 5. */
    public static List<OrganizationDelta> compare(List<VersionLine> from, List<VersionLine> to) {
        Map<Key, long[]> amounts = new TreeMap<>(KEY_ORDER);
        add(amounts, from, 0);
        add(amounts, to, 1);

        Map<Integer, List<LineDelta>> byOrganization = new TreeMap<>();
        for (Map.Entry<Key, long[]> entry : amounts.entrySet()) {
            Key key = entry.getKey();
            long fromAmount = entry.getValue()[0];
            long toAmount = entry.getValue()[1];
            Integer routeId = key.routeId() == NO_ROUTE ? null : key.routeId();
            byOrganization.computeIfAbsent(key.organizationId(), id -> new ArrayList<>())
                    .add(new LineDelta(key.organizationId(), routeId, key.revenueClass(), fromAmount, toAmount,
                            toAmount - fromAmount));
        }

        List<OrganizationDelta> result = new ArrayList<>();
        for (Map.Entry<Integer, List<LineDelta>> entry : byOrganization.entrySet()) {
            long fromTotal = entry.getValue().stream().mapToLong(LineDelta::fromAmountVnd).sum();
            long toTotal = entry.getValue().stream().mapToLong(LineDelta::toAmountVnd).sum();
            result.add(new OrganizationDelta(entry.getKey(), fromTotal, toTotal, toTotal - fromTotal, entry.getValue()));
        }
        return result;
    }

    // An organization-level line has no route; it sorts first.
    private static final int NO_ROUTE = Integer.MIN_VALUE;

    // Adds the amounts of one version into the grouped map, summing lines that share organization, route and class.
    private static void add(Map<Key, long[]> amounts, List<VersionLine> lines, int side) {
        for (VersionLine line : lines) {
            int routeId = line.routeId() == null ? NO_ROUTE : line.routeId();
            Key key = new Key(line.organizationId(), routeId, line.revenueClass());
            amounts.computeIfAbsent(key, k -> new long[2])[side] += line.amountVnd();
        }
    }
}
