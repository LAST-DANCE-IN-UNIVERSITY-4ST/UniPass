package vn.unipass.clearing;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.unipass.domain.clearing.PassAllocationRouteLine;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.enums.AllocationBucket;
import vn.unipass.service.PassAllocation;

/**
 * Test double of module Thu's PassAllocation: returns the windows a test puts in and records what the run marks. Its two
 * prepared windows carry only the locked figures of docs/database/08-revenue-clearing.md §7 (03-giao-dien-module §3).
 */
public class FakePassAllocation implements PassAllocation {

    public static final UUID CASE_300K = UUID.fromString("00000000-0000-7000-8102-000000000001");
    public static final UUID CASE_500K = UUID.fromString("00000000-0000-7000-8102-000000000002");
    public static final int BUS_ROUTE = 11;
    public static final int METRO_ROUTE = 22;
    public static final short BUS = 1;
    public static final short METRO = 2;

    private final int transerco;
    private final int metro;
    private final List<PassAllocationWindow> windows = new ArrayList<>();
    private final List<UUID> marked = new ArrayList<>();

    public FakePassAllocation(int transercoOrganizationId, int metroOrganizationId) {
        this.transerco = transercoOrganizationId;
        this.metro = metroOrganizationId;
    }

    // The 300,000 VND case: metro 216,585 and bus 83,415 (08 §7; 00-danh-gia-va-pham-vi.md §5).
    public FakePassAllocation with300kCase() {
        windows.add(new PassAllocationWindow(CASE_300K, AllocationBucket.ROUTE_PRORATA, List.of(
                new PassAllocationRouteLine(METRO_ROUTE, metro, METRO, 44, 352_000L, 216_585L),
                new PassAllocationRouteLine(BUS_ROUTE, transerco, BUS, 44, 264_000L, 83_415L))));
        return this;
    }

    // The 500,000 VND case: bus 209,924 and metro 290,076 (08 §7; srs-08 Q17).
    public FakePassAllocation with500kCase() {
        windows.add(new PassAllocationWindow(CASE_500K, AllocationBucket.ROUTE_PRORATA, List.of(
                new PassAllocationRouteLine(BUS_ROUTE, transerco, BUS, 20, 50_000L, 209_924L),
                new PassAllocationRouteLine(METRO_ROUTE, metro, METRO, 10, 40_000L, 290_076L))));
        return this;
    }

    public FakePassAllocation with(PassAllocationWindow window) {
        windows.add(window);
        return this;
    }

    public List<UUID> marked() {
        return List.copyOf(marked);
    }

    @Override
    public List<PassAllocationWindow> windowsForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd) {
        return List.copyOf(windows);
    }

    @Override
    public void markIncluded(UUID settlementRunId, Collection<UUID> passAllocationIds) {
        marked.addAll(passAllocationIds);
    }

    // Gives back what the run marked, as the real one does when a run is voided (UNI-88 Q8); the windows stay takeable.
    @Override
    public int releaseFromRun(UUID settlementRunId) {
        int released = marked.size();
        marked.clear();
        return released;
    }
}
