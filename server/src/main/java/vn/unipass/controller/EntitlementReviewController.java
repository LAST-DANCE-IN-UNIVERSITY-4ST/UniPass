package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.entitlement.ApproveEntitlementRequest;
import vn.unipass.dto.request.entitlement.RejectEntitlementRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EntitlementReviewService;

@Tag(name = "Entitlement", description = "Đo (Measure): staff review of entitlement applications (UNI-102 Q7–Q8).")
@RestController
@RequestMapping("/entitlements")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EntitlementReviewController {

    EntitlementReviewService entitlementReviewService;
    CurrentUserService currentUserService;

    @Operation(summary = "List entitlement applications for review",
            description = "Needs ENTITLEMENT:REVIEW. Optional approvalStatus filter (PENDING, APPROVED, REJECTED). Source: UNI-102 Q3 b, Q7 c.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application list.")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @GetMapping
    public ApiResponse<List<EntitlementApplicationResponse>> list(
            @Parameter(description = "Optional ApprovalStatus filter.") @RequestParam(required = false) String approvalStatus) {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_LIST_SUCCESS,
                entitlementReviewService.listApplications(approvalStatus));
    }

    @Operation(summary = "Get one entitlement application",
            description = "Needs ENTITLEMENT:REVIEW. Includes evidence metadata. Source: UNI-102 Q3 b.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application detail."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found (ENTITLEMENT_APPLICATION_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @GetMapping("/{passengerEntitlementId}")
    public ApiResponse<EntitlementApplicationResponse> get(
            @Parameter(description = "PassengerEntitlementId.") @PathVariable UUID passengerEntitlementId) {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_DETAIL_SUCCESS,
                entitlementReviewService.getApplication(passengerEntitlementId));
    }

    @Operation(summary = "Download entitlement evidence image",
            description = "Needs ENTITLEMENT:REVIEW. Source: UNI-102 Q3 b, Q10 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Image bytes."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Evidence missing (EVIDENCE_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @GetMapping("/{passengerEntitlementId}/evidence/{evidenceId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable UUID passengerEntitlementId, @PathVariable Long evidenceId) {
        DownloadedEvidence evidence = entitlementReviewService.downloadEvidence(passengerEntitlementId, evidenceId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Get a signed URL of an entitlement evidence image",
            description = "Needs ENTITLEMENT:REVIEW. Returns a short-lived URL the browser opens directly on the file store. Source: UNI-102 Q3 b; UNI-86 Q12.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The signed URL and when it expires."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Evidence missing (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The file store did not answer in time (EVIDENCE_STORAGE_UNAVAILABLE).")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @GetMapping("/{passengerEntitlementId}/evidence/{evidenceId}/download-url")
    public ApiResponse<EvidenceUrlResponse> evidenceUrl(
            @PathVariable UUID passengerEntitlementId, @PathVariable Long evidenceId) {
        return ApiResponse.success(ResponseMessage.EVIDENCE_URL_SUCCESS,
                entitlementReviewService.evidenceUrl(passengerEntitlementId, evidenceId));
    }

    @Operation(summary = "Approve a pending entitlement application",
            description = "Needs ENTITLEMENT:REVIEW. Sets APPROVED and ValidFrom/ValidTo from DefaultValidityMonths. "
                    + "For FREE_ELDERLY the optional body may carry the date of birth the reviewer confirmed from the card; "
                    + "the person must be 60 on the approval day (422 ENTITLEMENT_SENIOR_UNDER_AGE otherwise) and a pending citizen ID is approved with it. "
                    + "Source: UNI-102 Q8 b, Q9 a; UNI-97 SPECS §4.15 Q104.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Approved application."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Not PENDING (ENTITLEMENT_NOT_PENDING)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "FREE_ELDERLY and the person is not 60 on the approval day (ENTITLEMENT_SENIOR_UNDER_AGE).")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @PostMapping("/{passengerEntitlementId}/approve")
    public ApiResponse<EntitlementApplicationResponse> approve(
            @PathVariable UUID passengerEntitlementId, @RequestBody(required = false) ApproveEntitlementRequest request) {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_APPROVE_SUCCESS,
                entitlementReviewService.approve(passengerEntitlementId, currentUserService.currentUserId(),
                        request == null ? null : request.getConfirmedDateOfBirth()));
    }

    @Operation(summary = "Reject a pending entitlement application",
            description = "Needs ENTITLEMENT:REVIEW. Send parts (IDENTITY, PROOF, FACE), each with its own note; parts not listed pass. Older clients send one rejectReason. Source: UNI-102 Q8 b; UNI-97 SPECS §4.18.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rejected application."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No parts and no reason (ENTITLEMENT_REJECT_REASON_REQUIRED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Not PENDING (ENTITLEMENT_NOT_PENDING), or the IDENTITY part while the citizen ID is not PENDING (ENTITLEMENT_REJECT_IDENTITY_NOT_PENDING)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "A part has no file in this application, is listed twice or has no note (ENTITLEMENT_REJECT_PART_INVALID).")
    })
    @PreAuthorize("hasAuthority('ENTITLEMENT:REVIEW')")
    @PostMapping("/{passengerEntitlementId}/reject")
    public ApiResponse<EntitlementApplicationResponse> reject(
            @PathVariable UUID passengerEntitlementId, @Valid @RequestBody RejectEntitlementRequest request) {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_REJECT_SUCCESS,
                request.getParts() == null || request.getParts().isEmpty()
                        ? entitlementReviewService.reject(passengerEntitlementId, currentUserService.currentUserId(), request.getRejectReason())
                        : entitlementReviewService.reject(passengerEntitlementId, currentUserService.currentUserId(), request.getParts()));
    }
}
