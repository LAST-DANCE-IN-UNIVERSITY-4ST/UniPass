package vn.unipass.domain.clearing;

import java.util.List;
import java.util.UUID;
import vn.unipass.enums.AllocationBucket;

/**
 * One month window of a time pass with its route lines; an UNALLOCATED_POOL window has none. Source:
 * docs/database/08-revenue-clearing.md §4.3, §4.4; srs-08 Q81.
 */
public record PassAllocationWindow(UUID passAllocationId, AllocationBucket bucket, List<PassAllocationRouteLine> lines) {

    public PassAllocationWindow {
        lines = List.copyOf(lines);
    }
}
