package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.clearing.ApproveSettlementRunRequest;
import vn.unipass.dto.request.clearing.CreateSettlementRunRequest;
import vn.unipass.dto.request.clearing.RejectSettlementRunRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.PageResponse;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementRunComparisonResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementRunDetailResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;
import vn.unipass.service.SettlementRunService;

@Tag(name = "SettlementRun", description = "Chia & Duyệt (Clearing): open, calculate, void and read a monthly settlement run. "
        + "Every write on a VOID run (calculate, recalculate, submit, approve, reject, allocation job, decision files) answers 422 SETTLEMENT_RUN_VOIDED.")
@RestController
@RequestMapping("/settlement-runs")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementRunController {

    SettlementRunService settlementRunService;

    @Operation(summary = "Open a monthly settlement run",
            description = "Needs the SETTLEMENT:RUN permission. Opens the REGULAR MONTHLY run of the given month in DRAFT, version 1, "
                    + "numbered CLR-<first day yyyyMMdd>-<3-digit counter> (October 2026: CLR-20261001-001). The month may be the "
                    + "current month in Vietnam time or an earlier one. The caller becomes the maker. "
                    + "Source: srs-08 UP-CLR-17, UP-CLR-23, UP-CLR-24; docs/database/08-revenue-clearing.md §4.8.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "The new run, with no statement and no line yet."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The month is missing or not yyyy-MM (SETTLEMENT_PERIOD_INVALID)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The month already has a regular run (SETTLEMENT_RUN_ALREADY_EXISTS)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The month has not started yet in Vietnam time (SETTLEMENT_PERIOD_IN_FUTURE).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:RUN')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<SettlementRunDetailResponse> createRun(@Valid @RequestBody CreateSettlementRunRequest request) {
        return ApiResponse.<SettlementRunDetailResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.SETTLEMENT_CREATED_SUCCESS.getMessage())
                .data(settlementRunService.createMonthlyRun(request))
                .build();
    }

    @Operation(summary = "Run the DTi allocation job for a settlement period",
            description = "Needs the SETTLEMENT:RUN permission. Calls module Thu's allocateDueWindows for every monthly window "
                    + "whose WindowEnd is on or before this run's PeriodEnd and has no allocation yet, writing tblPassAllocation "
                    + "and tblPassAllocationLine. The run stays DRAFT. Call POST .../calculations afterwards to take those "
                    + "windows into the run. Source: docs/database/08-revenue-clearing.md §6 step 3; UNI-32 Q3(1).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "The run, still DRAFT; due windows of the period are now allocated."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404",
                    description = "No such run (SETTLEMENT_RUN_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/allocation-jobs")
    public ApiResponse<SettlementRunDetailResponse> runAllocationJob(
            @Parameter(description = "Run whose PeriodEnd is the job's asOf date.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_ALLOCATION_JOB_SUCCESS,
                settlementRunService.runAllocationJob(settlementRunId));
    }

    @Operation(summary = "Calculate a settlement run",
            description = "Needs the SETTLEMENT:RUN permission, and only the maker of the run may call it. Takes a DRAFT run to CALCULATED "
                    + "in one transaction: one PASS_PRORATA line per time-pass route share whose window ends in the period, one "
                    + "SINGLE_RIDE line per organization, route and business date, one DRAFT statement per settlement party (also when "
                    + "every figure is 0), the run totals, the input data hash, and marks the allocations as included. Amounts are copied, "
                    + "never split or rounded; subsidy, cash and deductions are 0. Recalculation is not supported yet. "
                    + "Source: srs-08 UP-CLR-02, 11, 12, 18, 21, 25 and §3.3; docs/database/08-revenue-clearing.md §4.8–§4.10.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The calculated run with its statements and lines."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks SETTLEMENT:RUN, or is not the maker of this run (SETTLEMENT_RUN_NOT_MAKER)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not DRAFT (SETTLEMENT_RUN_NOT_DRAFT), or an allocation changed during the calculation (SETTLEMENT_ALLOCATION_CHANGED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "An allocation of a fixed-route ticket is in the period (SETTLEMENT_ALLOCATION_BUCKET_UNSUPPORTED), or a route share or single-ride row, even one of 0 VND, belongs to an organization that is not a settlement party (SETTLEMENT_PARTY_MISSING).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/calculations")
    public ApiResponse<SettlementRunDetailResponse> calculateRun(
            @Parameter(description = "Run to calculate.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_CALCULATED_SUCCESS, settlementRunService.calculateRun(settlementRunId));
    }

    @Operation(summary = "Recalculate a settlement run",
            description = "Needs the SETTLEMENT:RUN permission, and only the maker of the run may call it. Allowed when the run is in "
                    + "CALCULATED or REJECTED status. Increments RunVersion, moves current version statements to SUPERSEDED, and creates "
                    + "a fresh set of DRAFT statements and lines for the new version. Source: srs-08 UP-CLR-14, 20; 08 §4.8, §4.10.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The recalculated run with its new statements and lines."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller is not the maker of this run (SETTLEMENT_RUN_NOT_MAKER)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not in CALCULATED or REJECTED (SETTLEMENT_RUN_NOT_RECALCULABLE).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/recalculations")
    public ApiResponse<SettlementRunDetailResponse> recalculateRun(
            @Parameter(description = "Run to recalculate.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_RECALCULATED_SUCCESS, settlementRunService.recalculateRun(settlementRunId));
    }

    @Operation(summary = "List statements of a settlement run",
            description = "Needs the SETTLEMENT:READ permission. Returns statements of the requested version (defaults to current runVersion). "
                    + "Scoped by OWN_ORGANIZATION for operator accountants. Source: srs-08 UP-CLR-20, UP-IAM-11.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "List of statements for the run version."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{settlementRunId}/statements")
    public ApiResponse<List<OperatorStatementResponse>> listStatements(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "Run version (defaults to current version).") @RequestParam(required = false) Short version) {
        return ApiResponse.success(ResponseMessage.STATEMENT_LIST_SUCCESS, settlementRunService.listStatements(settlementRunId, version));
    }

    @Operation(summary = "Read a settlement run",
            description = "Needs the SETTLEMENT:READ permission. Returns the run, and the statements and lines of its current version. "
                    + "An operator accountant (own-organization scope) gets the header only, without totals, input hash, maker or notes, "
                    + "and only the statements and lines of the own organization; a run without a statement of the own organization "
                    + "is 404. Source: docs/database/08-revenue-clearing.md §4.8–§4.10; UNI-73 B23–B25.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The run with its statements and lines."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{settlementRunId}")
    public ApiResponse<SettlementRunDetailResponse> getRun(@Parameter(description = "Run to read.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_DETAIL_SUCCESS, settlementRunService.getRun(settlementRunId));
    }

    @Operation(summary = "List settlement runs",
            description = "Needs the SETTLEMENT:READ permission. Runs with the latest period first. An operator accountant "
                    + "(own-organization scope) sees only runs that have a statement of the own organization, header only. "
                    + "Page starts at 0; size is 1 to 100, otherwise 400 (INVALID_KEY).")
    @ApiResponses(@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "One page of runs."))
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping
    public ApiResponse<PageResponse<SettlementRunSummaryResponse>> listRuns(
            @Parameter(description = "Page number, from 0.") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size, 1 to 100.") @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_LIST_SUCCESS, settlementRunService.listRuns(page, size));
    }

    @Operation(summary = "Submit settlement run for approval",
            description = "Needs the SETTLEMENT:RUN permission, and only the maker of the run may call it. Run must be in CALCULATED "
                    + "status with all current version statements in CONFIRMED status. Input data hash is verified. Transitions run to "
                    + "PENDING_APPROVAL. Source: srs-08 UP-CLR-14, 26; docs/database/08-revenue-clearing.md §4.8.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The run submitted for approval."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller is not the maker of this run (SETTLEMENT_RUN_NOT_MAKER)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not CALCULATED (SETTLEMENT_RUN_NOT_CALCULATED), has unconfirmed statements (SETTLEMENT_STATEMENTS_NOT_CONFIRMED), or input data hash changed (SETTLEMENT_INPUT_DATA_CHANGED).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/submit")
    public ApiResponse<SettlementRunDetailResponse> submitRun(
            @Parameter(description = "Run to submit for approval.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_SUBMITTED_SUCCESS, settlementRunService.submitRun(settlementRunId));
    }

    @Operation(summary = "Void a settlement run",
            description = "Needs the SETTLEMENT:VOID permission and the demo switch SETTLEMENT_RUN_VOID_ENABLED turned on. Voids the run "
                    + "from any status: the run becomes VOID (final), the time-pass allocations it took go back to CALCULATED with no run, "
                    + "and a new REGULAR run of the same month can then be opened. Nothing is deleted: statements, lines, approvals and "
                    + "files stay as audit evidence. Any later write on a VOID run answers 422 SETTLEMENT_RUN_VOIDED. "
                    + "Source: .vibe/UNI-88/SPECS.md B1 to B9, Q1, Q4, Q6, Q8, Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The run, now VOID, with voidable false."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Voiding is switched off (SETTLEMENT_RUN_VOID_DISABLED) or the caller lacks SETTLEMENT:VOID."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The run is already VOID (SETTLEMENT_RUN_VOIDED), or an adjustment run that is not VOID still points at it (SETTLEMENT_RUN_HAS_ADJUSTMENT).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:VOID')")
    @PostMapping("/{settlementRunId}/void")
    public ApiResponse<SettlementRunDetailResponse> voidRun(
            @Parameter(description = "Run to void.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_VOIDED_SUCCESS, settlementRunService.voidRun(settlementRunId));
    }

    @Operation(summary = "Approve a settlement run",
            description = "Needs the SETTLEMENT:APPROVE permission. Maker cannot approve. Run must be in PENDING_APPROVAL (step 1) or "
                    + "LEVEL_1_APPROVED (step 2). Approver must match required role and organization type in tblApprovalPolicy. Recomputed "
                    + "input hash is verified; if mismatched, run is automatically REJECTED. When all policies for a step are satisfied, "
                    + "run transitions to LEVEL_1_APPROVED or APPROVED. When APPROVED, statements transition to FINAL. "
                    + "Source: srs-08 UP-CLR-06, 07, 15, 16, 26, 27, 28; docs/database/08-revenue-clearing.md §4.12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The run approved at this step."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The approver's role or organization does not match the policy (APPROVAL_POLICY_NOT_MATCHED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not awaiting approval (SETTLEMENT_RUN_NOT_AWAITING_APPROVAL), approver already decided in this version (APPROVER_ALREADY_DECIDED), policy already approved (POLICY_ALREADY_APPROVED), or input data hash changed (SETTLEMENT_INPUT_DATA_CHANGED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The maker cannot approve their own run (MAKER_CANNOT_APPROVE).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/approve")
    public ApiResponse<SettlementRunDetailResponse> approveRun(
            @Parameter(description = "Run to approve.") @PathVariable UUID settlementRunId,
            @Valid @RequestBody(required = false) ApproveSettlementRunRequest request) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_APPROVED_SUCCESS, settlementRunService.approveRun(settlementRunId, request));
    }

    @Operation(summary = "Reject a settlement run",
            description = "Needs the SETTLEMENT:APPROVE permission. Maker cannot reject. Run must be in PENDING_APPROVAL or LEVEL_1_APPROVED. "
                    + "Requires mandatory rejection reason (up to 500 characters). Approver must match required role and organization type in "
                    + "tblApprovalPolicy. Recomputed input hash is verified; if mismatched, run is automatically REJECTED. Transitions run to "
                    + "REJECTED. Recalculation is required before re-submitting. Source: srs-08 UP-CLR-22, 26; docs/database/08-revenue-clearing.md §4.12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The rejected run."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The rejection reason is missing or longer than 500 characters (APPROVAL_REJECT_REASON_REQUIRED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The approver's role or organization does not match the policy (APPROVAL_POLICY_NOT_MATCHED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not awaiting approval (SETTLEMENT_RUN_NOT_AWAITING_APPROVAL), approver already decided in this version (APPROVER_ALREADY_DECIDED), or input data hash changed (SETTLEMENT_INPUT_DATA_CHANGED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The maker cannot reject their own run (MAKER_CANNOT_APPROVE).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')")
    @PostMapping("/{settlementRunId}/reject")
    public ApiResponse<SettlementRunDetailResponse> rejectRun(
            @Parameter(description = "Run to reject.") @PathVariable UUID settlementRunId,
            @Valid @RequestBody RejectSettlementRunRequest request) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_REJECTED_SUCCESS, settlementRunService.rejectRun(settlementRunId, request));
    }

    @Operation(summary = "List approval history of a settlement run",
            description = "Needs SETTLEMENT:RUN or SETTLEMENT:APPROVE permission. Lists approval and rejection records for the run, "
                    + "latest version first. Source: docs/database/08-revenue-clearing.md §4.12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "List of approval records for the run."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')")
    @GetMapping("/{settlementRunId}/approvals")
    public ApiResponse<List<SettlementApprovalResponse>> listApprovals(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_APPROVAL_LIST_SUCCESS, settlementRunService.listApprovals(settlementRunId));
    }

    @Operation(summary = "Upload a file for the coming decision on a settlement run",
            description = "Needs SETTLEMENT:APPROVE or SETTLEMENT:RUN (the maker is then refused with MAKER_CANNOT_APPROVE, like approve and reject). Multipart form field 'file'. The run must be PENDING_APPROVAL or LEVEL_1_APPROVED and the caller "
                    + "must not be its maker. The file waits until the caller approves or rejects; a rejection needs at least one. "
                    + "Allowed: PDF, DOCX, XLSX, CSV, PNG, JPG; 5 MB each; 5 files per decision. "
                    + "Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §3 nguyên tắc 8, §7 bước 6, 7; srs-08 UP-CLR-29.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "The stored file."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Empty file (EVIDENCE_FILE_EMPTY), type (EVIDENCE_FILE_TYPE_UNSUPPORTED), size (EVIDENCE_FILE_SIZE_EXCEEDED) or count (EVIDENCE_FILE_COUNT_EXCEEDED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The run is not awaiting approval (SETTLEMENT_RUN_NOT_AWAITING_APPROVAL)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The caller is the maker of the run (MAKER_CANNOT_APPROVE).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/{settlementRunId}/decision-evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StatementEvidenceResponse> uploadDecisionEvidence(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "File (PDF, DOCX, XLSX, CSV, PNG, JPG, max 5 MB).") @RequestParam("file") MultipartFile file) {
        return ApiResponse.<StatementEvidenceResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.DECISION_EVIDENCE_UPLOADED_SUCCESS.getMessage())
                .data(settlementRunService.uploadDecisionEvidence(settlementRunId, file))
                .build();
    }

    @Operation(summary = "Delete a file that waits for the decision",
            description = "Needs SETTLEMENT:APPROVE or SETTLEMENT:RUN. Only the person who uploaded the file may delete it, and only before the decision it "
                    + "belongs to is made. Source: srs-08 UP-CLR-29.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The file is deleted."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such file, or it is not the caller's (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The file already belongs to a decision (EVIDENCE_LOCKED_AFTER_DISPUTE).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:APPROVE', 'SETTLEMENT:RUN')")
    @DeleteMapping("/{settlementRunId}/decision-evidence/{evidenceId}")
    public ApiResponse<Void> deleteDecisionEvidence(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId) {
        settlementRunService.deleteDecisionEvidence(settlementRunId, evidenceId);
        return ApiResponse.success(ResponseMessage.DECISION_EVIDENCE_DELETED_SUCCESS, null);
    }

    @Operation(summary = "Download a file of a decision",
            description = "Needs SETTLEMENT:RUN or SETTLEMENT:APPROVE. Streams the file attached to an approval or rejection. A file still waiting "
                    + "for its decision is visible only to the person who uploaded it. Source: srs-08 UP-CLR-29.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The file stream."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such file (EVIDENCE_NOT_FOUND).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')")
    @GetMapping("/{settlementRunId}/decision-evidence/{evidenceId}/download")
    public ResponseEntity<Resource> downloadDecisionEvidence(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId,
            @Parameter(description = "Display inline in browser preview if true, attachment if false.")
            @RequestParam(required = false, defaultValue = "false") boolean inline) {
        DownloadedEvidence evidence = settlementRunService.downloadDecisionEvidence(settlementRunId, evidenceId);
        String dispositionType = inline ? "inline" : "attachment";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, dispositionType + "; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Get a signed URL of a file of a decision",
            description = "Needs SETTLEMENT:RUN or SETTLEMENT:APPROVE, the same rule as the download: a file still waiting for its decision "
                    + "is visible only to the person who uploaded it. Returns a short-lived URL the browser opens directly on the file "
                    + "store. Source: srs-08 UP-CLR-29; UNI-86 Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The signed URL and when it expires."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such file, or it is not visible to the caller (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The file store did not answer in time (EVIDENCE_STORAGE_UNAVAILABLE).")
    })
    @PreAuthorize("hasAnyAuthority('SETTLEMENT:RUN', 'SETTLEMENT:APPROVE')")
    @GetMapping("/{settlementRunId}/decision-evidence/{evidenceId}/download-url")
    public ApiResponse<EvidenceUrlResponse> decisionEvidenceUrl(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId) {
        return ApiResponse.success(ResponseMessage.EVIDENCE_URL_SUCCESS, settlementRunService.decisionEvidenceUrl(settlementRunId, evidenceId));
    }

    @Operation(summary = "Compare two versions of a settlement run",
            description = "Needs SETTLEMENT:READ. Shows, per organization, route and revenue class, the amount in each version and the "
                    + "difference (later minus earlier), in VND. By default the current version against the one before; fromVersion and "
                    + "toVersion choose others. An operator's accountant sees only their own organization. "
                    + "Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 5, §8.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The changes between the two versions."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such run (SETTLEMENT_RUN_NOT_FOUND) or no such version (SETTLEMENT_VERSION_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{settlementRunId}/comparisons")
    public ApiResponse<SettlementRunComparisonResponse> compareVersions(
            @Parameter(description = "Run ID.") @PathVariable UUID settlementRunId,
            @Parameter(description = "Earlier version. Default: the one before toVersion.") @RequestParam(required = false) Short fromVersion,
            @Parameter(description = "Later version. Default: the current version.") @RequestParam(required = false) Short toVersion) {
        return ApiResponse.success(ResponseMessage.SETTLEMENT_COMPARISON_SUCCESS,
                settlementRunService.compareVersions(settlementRunId, fromVersion, toVersion));
    }
}
