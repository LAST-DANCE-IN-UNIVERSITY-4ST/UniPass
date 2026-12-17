package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.domain.clearing.SubsidyLine;

/**
 * Interface of module Thu (Tuấn Anh), used by the settlement run of module Chia & Duyệt to take the state-paid revenue of riders
 * who ride free: the free entitlements (QĐ 3316 mục 3.3) and the Ring 1 bus waiver (NQ 68/2026 Điều 8 khoản 1). The run only reads
 * the lines and voids them with itself; the maths and the tables stay with the provider, the same shape as {@link PassAllocation}.
 * Source: .vibe/UNI-99/SPECS.md Q1 (a), Q3, Q11; docs/database/08-revenue-clearing.md §4.5, §4.6; srs-08 Q81.
 */
public interface FreeTicketSubsidy {

    /**
     * Calculates the subsidy of the calendar month the run covers and returns one line per organization and route and kind
     * (amounts above 0 only). A live calculation of the same month is marked VOID first, so a recalculation never counts twice.
     * Throws SETTLEMENT_SUBSIDY_PERIOD_UNSUPPORTED when the period is not exactly one calendar month. Runs in the caller's transaction.
     */
    List<SubsidyLine> subsidyForRun(UUID settlementRunId, LocalDate periodStart, LocalDate periodEnd);

    /** Marks VOID every live calculation this run took, so a new run of the same month can calculate again. Returns how many. */
    int voidForRun(UUID settlementRunId);
}
