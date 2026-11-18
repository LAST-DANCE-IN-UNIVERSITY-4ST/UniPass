package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.clearing.ConfirmStatementRequest;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.StatementDetailResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.service.OperatorStatementService;

@Tag(name = "OperatorStatement", description = "Chia & Duyệt (Clearing): confirm, dispute, read operator statements and manage dispute evidence.")
@RestController
@RequestMapping("/operator-statements")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OperatorStatementController {

    OperatorStatementService operatorStatementService;

    @Operation(summary = "Read operator statement detail",
            description = "Needs the SETTLEMENT:READ permission. Scoped by OWN_ORGANIZATION: operator accountants can only view their own "
                    + "organization's statements. Includes route-by-route volume and distance breakdown (srs-08 UP-CLR-19) and attached dispute "
                    + "evidence files (srs-08 UP-CLR-29). Source: docs/database/08-revenue-clearing.md §4.10, §4.14.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The statement detail with route breakdown and evidence files."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks permission or belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such statement (STATEMENT_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{operatorStatementId}")
    public ApiResponse<StatementDetailResponse> getStatement(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId) {
        return ApiResponse.success(ResponseMessage.STATEMENT_DETAIL_SUCCESS, operatorStatementService.getStatement(operatorStatementId));
    }

    @Operation(summary = "Confirm an operator statement",
            description = "Needs the STATEMENT:CONFIRM permission with OWN_ORGANIZATION scope. The statement must be DRAFT in the current "
                    + "run version of a CALCULATED run. Moves the statement to CONFIRMED. Source: srs-08 UP-CLR-13, UP-IAM-11.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The confirmed statement."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks permission or belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such statement (STATEMENT_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The statement is not DRAFT or the run is not CALCULATED (STATEMENT_NOT_DRAFT).")
    })
    @PreAuthorize("hasAuthority('STATEMENT:CONFIRM')")
    @PostMapping("/{operatorStatementId}/confirm")
    public ApiResponse<StatementDetailResponse> confirmStatement(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Valid @RequestBody(required = false) ConfirmStatementRequest request) {
        return ApiResponse.success(ResponseMessage.STATEMENT_CONFIRMED_SUCCESS,
                operatorStatementService.confirmStatement(operatorStatementId, request));
    }

    @Operation(summary = "Dispute an operator statement",
            description = "Needs the STATEMENT:CONFIRM permission with OWN_ORGANIZATION scope. The statement must be DRAFT in the current "
                    + "run version of a CALCULATED run. Requires a non-blank comment up to 500 characters and at least one uploaded evidence file. "
                    + "Moves the statement to DISPUTED; the run remains in CALCULATED. Source: srs-08 UP-CLR-13, 14, UP-IAM-11; "
                    + "docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §7 bước 3.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The disputed statement."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "The dispute reason is missing or longer than 500 characters (STATEMENT_DISPUTE_REASON_REQUIRED), or no evidence file was uploaded (STATEMENT_DISPUTE_EVIDENCE_REQUIRED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks permission or belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such statement (STATEMENT_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The statement is not DRAFT (including AUTO_CONFIRMED) or the run is not CALCULATED (STATEMENT_NOT_DRAFT).")
    })
    @PreAuthorize("hasAuthority('STATEMENT:CONFIRM')")
    @PostMapping("/{operatorStatementId}/dispute")
    public ApiResponse<StatementDetailResponse> disputeStatement(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Valid @RequestBody DisputeStatementRequest request) {
        return ApiResponse.success(ResponseMessage.STATEMENT_DISPUTED_SUCCESS,
                operatorStatementService.disputeStatement(operatorStatementId, request));
    }

    @Operation(summary = "Upload statement dispute evidence file",
            description = "Needs the STATEMENT:CONFIRM permission with OWN_ORGANIZATION scope. Multipart form file. Statement must be in DRAFT "
                    + "status. Allowed formats: PDF, DOCX, XLSX, CSV, PNG, JPG. Max size: 5 MB. Max 5 files per statement. At least one file is needed "
                    + "before the statement can be disputed. Source: srs-08 UP-CLR-29, 08 §4.14; docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §7 bước 3.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "The uploaded evidence record."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "File size exceeded (EVIDENCE_FILE_SIZE_EXCEEDED), type unsupported (EVIDENCE_FILE_TYPE_UNSUPPORTED), count exceeded (EVIDENCE_FILE_COUNT_EXCEEDED), or file is empty (EVIDENCE_FILE_EMPTY)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks permission or belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such statement (STATEMENT_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The statement is not DRAFT (STATEMENT_NOT_DRAFT).")
    })
    @PreAuthorize("hasAuthority('STATEMENT:CONFIRM')")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/{operatorStatementId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<StatementEvidenceResponse> uploadEvidence(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Parameter(description = "Evidence file (PDF, DOCX, XLSX, CSV, PNG, JPG, max 5 MB).") @RequestParam("file") MultipartFile file) {
        return ApiResponse.<StatementEvidenceResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.EVIDENCE_UPLOADED_SUCCESS.getMessage())
                .data(operatorStatementService.uploadEvidence(operatorStatementId, file))
                .build();
    }

    @Operation(summary = "Download statement evidence file",
            description = "Needs the SETTLEMENT:READ permission with OWN_ORGANIZATION scope. Streams the evidence file content. "
                    + "Source: srs-08 UP-CLR-29, 08 §4.14.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The evidence file stream."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such evidence file (EVIDENCE_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{operatorStatementId}/evidence/{evidenceId}/download")
    public ResponseEntity<Resource> downloadEvidence(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId,
            @Parameter(description = "Display inline in browser preview if true, attachment if false.")
            @RequestParam(required = false, defaultValue = "false") boolean inline) {
        DownloadedEvidence evidence = operatorStatementService.downloadEvidence(operatorStatementId, evidenceId);
        String dispositionType = inline ? "inline" : "attachment";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, dispositionType + "; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Get a signed URL of a statement evidence file",
            description = "Needs the SETTLEMENT:READ permission with OWN_ORGANIZATION scope, the same rule as the download. Returns a "
                    + "short-lived URL the browser opens directly on the file store, so the preview does not pass through the API. "
                    + "Source: srs-08 UP-CLR-29, 08 §4.14; UNI-86 Q12.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The signed URL and when it expires."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such evidence file (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The file store did not answer in time (EVIDENCE_STORAGE_UNAVAILABLE).")
    })
    @PreAuthorize("hasAuthority('SETTLEMENT:READ')")
    @GetMapping("/{operatorStatementId}/evidence/{evidenceId}/download-url")
    public ApiResponse<EvidenceUrlResponse> evidenceUrl(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId) {
        return ApiResponse.success(ResponseMessage.EVIDENCE_URL_SUCCESS, operatorStatementService.evidenceUrl(operatorStatementId, evidenceId));
    }

    @Operation(summary = "Delete statement evidence file",
            description = "Needs the STATEMENT:CONFIRM permission with OWN_ORGANIZATION scope. Only allowed while the statement is still in DRAFT "
                    + "status (before dispute is submitted). Source: srs-08 UP-CLR-29, 08 §4.14.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Evidence file deleted successfully."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The caller lacks permission or belongs to another organization (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No such evidence file (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The statement has already been submitted/disputed (EVIDENCE_LOCKED_AFTER_DISPUTE).")
    })
    @PreAuthorize("hasAuthority('STATEMENT:CONFIRM')")
    @DeleteMapping("/{operatorStatementId}/evidence/{evidenceId}")
    public ApiResponse<Void> deleteEvidence(
            @Parameter(description = "Operator Statement ID.") @PathVariable UUID operatorStatementId,
            @Parameter(description = "Evidence ID.") @PathVariable Long evidenceId) {
        operatorStatementService.deleteEvidence(operatorStatementId, evidenceId);
        return ApiResponse.success(ResponseMessage.EVIDENCE_DELETED_SUCCESS, null);
    }
}

