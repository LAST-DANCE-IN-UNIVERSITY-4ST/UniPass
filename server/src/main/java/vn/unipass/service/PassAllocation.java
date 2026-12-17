package vn.unipass.service;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import vn.unipass.domain.clearing.PassAllocationWindow;

/**
 * Interface of module Thu (Tuấn Anh), used by the settlement run of module Chia & Duyệt to take time-pass allocations. The
 * run only reads and marks; the DTi split stays with the provider. Until Tuấn Anh ships the real one, TemporaryPassAllocation
 * reads tblPassAllocation directly. Source: docs/specs/architecture/03-giao-dien-module.md (PassAllocation); srs-08 Q81;
 * docs/database/08-revenue-clearing.md §4.3, §4.4; UNI-66 Q1.
 */
public interface PassAllocation {

    /**
     * Windows with WindowEnd between periodStart and periodEnd (both included) that are CALCULATED and in no run, or that
     * already belong to this run (a recalculation), each with its route lines (UNI-66 Q1 (a)).
     */
    List<PassAllocationWindow> windowsForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd);

    /**
     * Marks the windows INCLUDED_IN_SETTLEMENT in this run. Throws SETTLEMENT_ALLOCATION_CHANGED (409) when one of them is no
     * longer CALCULATED and free, or this run's, so the caller's transaction rolls back (UNI-66 Q1 (d)).
     */
    void markIncluded(UUID settlementRunId, Collection<UUID> passAllocationIds);

    /**
     * Gives back every window this run took: INCLUDED_IN_SETTLEMENT becomes CALCULATED and the run link is cleared, so a new run
     * of the same month can take them again. Returns how many windows were released. Source: .vibe/UNI-88/SPECS.md B4, Q8.
     */
    int releaseFromRun(UUID settlementRunId);
}
