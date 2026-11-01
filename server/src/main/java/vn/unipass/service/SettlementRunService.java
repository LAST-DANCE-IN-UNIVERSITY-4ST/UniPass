package vn.unipass.service;

import java.util.UUID;
import vn.unipass.dto.request.clearing.CreateSettlementRunRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.clearing.SettlementRunDetailResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;

/** The maker's work on a monthly settlement run: open it, calculate it, read it. Source: srs-08 §3.3; UNI-66 B15–B36. */
public interface SettlementRunService {

    /** Opens the REGULAR monthly run of a month in DRAFT, version 1. Source: srs-08 UP-CLR-17, 23, 24; UNI-66 Q5, Q7. */
    SettlementRunDetailResponse createMonthlyRun(CreateSettlementRunRequest request);

    /** Calculates a DRAFT run: lines, one statement per party, totals, input hash, allocations marked. Source: srs-08 §3.3; UNI-66 §2.1. */
    SettlementRunDetailResponse calculateRun(UUID settlementRunId);

    /** Reads a run with the statements and lines of its current version. Source: UNI-66 Q11 (b). */
    SettlementRunDetailResponse getRun(UUID settlementRunId);

    /** Lists runs, latest period first. Source: UNI-66 Q11 (a). */
    PageResponse<SettlementRunSummaryResponse> listRuns(int page, int size);

    /** Recalculates a run: increments RunVersion, supersedes earlier statements, writes new DRAFT statements and lines. Source: UP-CLR-14, 20. */
    SettlementRunDetailResponse recalculateRun(UUID settlementRunId);

    /** Lists statements of a run, optionally for a specific version, scoped by organization if caller has OWN_ORGANIZATION. Source: UP-CLR-20, UP-IAM-11. */
    java.util.List<vn.unipass.dto.response.clearing.OperatorStatementResponse> listStatements(UUID settlementRunId, Short version);
}
