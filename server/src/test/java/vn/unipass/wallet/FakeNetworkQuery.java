package vn.unipass.wallet;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;
import vn.unipass.service.NetworkQuery;

/**
 * Fake of module Đo's NetworkQuery for UNI-27 tests: three route variants with the cumulative metres of TEST.md.
 * Bus A ends 15,000 m from stop 1 (Q2); bus B ends exactly 6,000 m from stop 1; the metro variant has stations 1, 2 and 12
 * at 0, 700 and 12,500 m (UNI-24 T1, T2). zoneCode / operatorOrganizationId are stubs for UNI-59 interface growth.
 */
public class FakeNetworkQuery implements NetworkQuery {

    public static final int BUS_A = 9001;
    public static final int BUS_B = 9002;
    public static final int METRO = 9101;

    private final Map<Integer, TreeMap<Integer, Integer>> variants = Map.of(
            BUS_A, new TreeMap<>(Map.of(1, 0, 2, 6000, 3, 15000)),
            BUS_B, new TreeMap<>(Map.of(1, 0, 2, 6000)),
            METRO, new TreeMap<>(Map.of(1, 0, 2, 700, 12, 12500)));

    @Override
    public int distanceMetres(int routeVariantId, int fromSeqNo, int toSeqNo) {
        return cumulative(routeVariantId, toSeqNo) - cumulative(routeVariantId, fromSeqNo);
    }

    @Override
    public int distanceToTerminalMetres(int routeVariantId, int fromSeqNo) {
        TreeMap<Integer, Integer> stops = variants.get(routeVariantId);
        return stops.lastEntry().getValue() - cumulative(routeVariantId, fromSeqNo);
    }

    @Override
    public String zoneCode(int stopId) {
        return "OUTSIDE";
    }

    @Override
    public int operatorOrganizationId(int routeId, LocalDate onDate) {
        return 1;
    }

    private int cumulative(int routeVariantId, int seqNo) {
        return variants.get(routeVariantId).get(seqNo);
    }
}
