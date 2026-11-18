package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.SettlementRunComparisonResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.dto.request.clearing.ApproveSettlementRunRequest;
import vn.unipass.dto.request.clearing.CreateSettlementRunRequest;
import vn.unipass.dto.request.clearing.RejectSettlementRunRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementRunDetailResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;

/** The maker's work on a monthly settlement run: open it, calculate it, read it. Source: srs-08 §3.3; UNI-66 B15–B36. */
public interface SettlementRunService {

    /** Opens the REGULAR monthly run of a month in DRAFT, version 1. Source: srs-08 UP-CLR-17, 23, 24; UNI-66 Q5, Q7. */
    SettlementRunDetailResponse createMonthlyRun(CreateSettlementRunRequest request);

    /**
     * Runs Tuấn Anh's DTi allocation job for windows ending on or before this run's PeriodEnd, so the later calculation
     * can read them. Source: docs/database/08-revenue-clearing.md §6 bước 3; UNI-32 Q3(1).
     */
    SettlementRunDetailResponse runAllocationJob(UUID settlementRunId);

    /** Calculates a DRAFT run: lines, one statement per party, totals, input hash, allocations marked. Source: srs-08 §3.3; UNI-66 §2.1. */
    SettlementRunDetailResponse calculateRun(UUID settlementRunId);

    /** Reads a run with the statements and lines of its current version. Source: UNI-66 Q11 (b). */
    SettlementRunDetailResponse getRun(UUID settlementRunId);

    /** Lists runs, latest period first. Source: UNI-66 Q11 (a). */
    PageResponse<SettlementRunSummaryResponse> listRuns(int page, int size);

    /** Recalculates a run: increments RunVersion, supersedes earlier statements, writes new DRAFT statements and lines. Source: UP-CLR-14, 20. */
    SettlementRunDetailResponse recalculateRun(UUID settlementRunId);

    /**
     * Voids a run from any status: the run becomes VOID, its allocations go back to CALCULATED, and nothing is deleted. Source:
     * .vibe/UNI-88/SPECS.md B1 to B8, Q1, Q4, Q6, Q8, Q12.
     */
    SettlementRunDetailResponse voidRun(UUID settlementRunId);

    /** Lists statements of a run, optionally for a specific version, scoped by organization if caller has OWN_ORGANIZATION. Source: UP-CLR-20, UP-IAM-11. */
    List<OperatorStatementResponse> listStatements(UUID settlementRunId, Short version);

    /** Submits a CALCULATED run for approval (CALCULATED -> PENDING_APPROVAL). Source: UP-CLR-14, 26. */
    SettlementRunDetailResponse submitRun(UUID settlementRunId);

    /** Approves a run awaiting approval (PENDING_APPROVAL -> LEVEL_1_APPROVED, or LEVEL_1_APPROVED -> APPROVED). Source: UP-CLR-06, 07, 15, 16, 27, 28. */
    SettlementRunDetailResponse approveRun(UUID settlementRunId, ApproveSettlementRunRequest request);

    /** Rejects a run awaiting approval (moves run to REJECTED, reason mandatory). Source: UP-CLR-22. */
    SettlementRunDetailResponse rejectRun(UUID settlementRunId, RejectSettlementRunRequest request);

    /** Lists approval history records for a run, with the files attached to each decision. Source: UNI-68; UNI-73 B14–B16. */
    List<SettlementApprovalResponse> listApprovals(UUID settlementRunId);

    /** Stores a file the approver attaches to the coming decision; it waits until approve or reject. Source: QT §7 bước 6, 7; UNI-73 Q4. */
    StatementEvidenceResponse uploadDecisionEvidence(UUID settlementRunId, MultipartFile file);

    /** Deletes the caller's own file that is still waiting for a decision. Source: UP-CLR-29; UNI-73 B16. */
    void deleteDecisionEvidence(UUID settlementRunId, Long evidenceId);

    /** Streams a file of a decision (or the caller's own waiting file). Source: UP-CLR-29; UNI-73 B16. */
    DownloadedEvidence downloadDecisionEvidence(UUID settlementRunId, Long evidenceId);

    /** Signed URL to open a decision file directly on the file store; same visibility rule as the download. UNI-86 Q12. */
    EvidenceUrlResponse decisionEvidenceUrl(UUID settlementRunId, Long evidenceId);

    /** Compares two versions of a run, by organization, route and revenue class. Source: QT §13.1 mục 5; UNI-73 B18. */
    SettlementRunComparisonResponse compareVersions(UUID settlementRunId, Short fromVersion, Short toVersion);
}
