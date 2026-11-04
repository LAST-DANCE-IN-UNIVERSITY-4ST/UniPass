package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.allocation.PassAllocationResponse;

/**
 * The PassAllocation interface of module Thu (Tuấn Anh) for module Đo/Kiên: the DTi allocation job, and the two functions
 * Kiên's settlement period reads and marks through. No controller, no login (called by a job or directly by Kiên's
 * period, UNI-32 Q3(1), Q5, Q81). Source: docs/specs/architecture/03-giao-dien-module.md (PassAllocation);
 * docs/database/00-danh-gia-va-pham-vi.md:194 (Q81).
 */
public interface PassAllocationService {

    /**
     * Computes DTi for every monthly window whose WindowEnd is on or before asOf and has no allocation yet, for every
     * activated time pass. Not scheduled; called by hand (UNI-32 Q3(1)).
     */
    void allocateDueWindows(LocalDate asOf);

    /**
     * Allocations a settlement period should read: WindowEnd in [periodStart, periodEnd] and not yet
     * INCLUDED_IN_SETTLEMENT, or already included by settlementRunId itself (recomputing the same period, Q81).
     */
    List<PassAllocationResponse> findForPeriod(LocalDate periodStart, LocalDate periodEnd, UUID settlementRunId);

    /** Marks the given allocations INCLUDED_IN_SETTLEMENT under settlementRunId (Q81). */
    void markIncludedInSettlement(List<UUID> passAllocationIds, UUID settlementRunId);
}
