package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import java.time.Duration;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.unipass.config.FileCacheProperties;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.identity.RejectIdentityRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.identity.IdentityReviewResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.IdentityReviewService;

@Tag(name = "Identity", description = "Đo (Measure): staff review of passenger identity photos (UNI-103 Q3 a).")
@RestController
@RequestMapping("/identities")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class IdentityReviewController {

    IdentityReviewService identityReviewService;
    CurrentUserService currentUserService;
    FileCacheProperties fileCacheProperties;

    @Operation(summary = "List identity reviews",
            description = "Needs IDENTITY:REVIEW (SUPPORT_AGENT / FMC). Optional reviewStatus filter.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review list.")
    })
    @PreAuthorize("hasAuthority('IDENTITY:REVIEW')")
    @GetMapping
    public ApiResponse<List<IdentityReviewResponse>> list(
            @Parameter(description = "Optional ReviewStatus filter.") @RequestParam(required = false) String reviewStatus) {
        return ApiResponse.success(ResponseMessage.IDENTITY_LIST_SUCCESS, identityReviewService.list(reviewStatus));
    }

    @Operation(summary = "Get one identity review",
            description = "Needs ENTITLEMENT:REVIEW. Source: UNI-103 Q3 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Review detail."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Not found (IDENTITY_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('IDENTITY:REVIEW')")
    @GetMapping("/{passengerIdentityId}")
    public ApiResponse<IdentityReviewResponse> get(@PathVariable Long passengerIdentityId) {
        return ApiResponse.success(ResponseMessage.IDENTITY_DETAIL_SUCCESS, identityReviewService.get(passengerIdentityId));
    }

    @Operation(summary = "Download identity photo",
            description = "Needs IDENTITY:REVIEW. Loads from PhotoStorageService (the configured file store, streamed). The answer carries "
                    + "Cache-Control: private so the browser may keep the photo for a short time. Source: UNI-103 Q2 a; UNI-86 Q12, Q14.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Image bytes."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Photo missing (EVIDENCE_NOT_FOUND).")
    })
    @PreAuthorize("hasAuthority('IDENTITY:REVIEW')")
    @GetMapping("/{passengerIdentityId}/photo/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long passengerIdentityId,
            @Parameter(description = "front or back") @RequestParam(defaultValue = "front") String side) {
        DownloadedEvidence evidence = identityReviewService.downloadPhoto(passengerIdentityId, side);
        // The browser may keep the photo for a short, private time so reopening it is instant (UNI-86 Q12 C, Q14).
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(fileCacheProperties.privateMaxAgeSeconds())).cachePrivate())
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Approve identity verification",
            description = "Sets COUNTER_VERIFIED and VerifiedMethod=COUNTER_MANUAL. Does not invent EKYC_ID. Source: UNI-103 Q9 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Approved."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Not PENDING (IDENTITY_NOT_PENDING).")
    })
    @PreAuthorize("hasAuthority('IDENTITY:REVIEW')")
    @PostMapping("/{passengerIdentityId}/approve")
    public ApiResponse<IdentityReviewResponse> approve(@PathVariable Long passengerIdentityId) {
        return ApiResponse.success(ResponseMessage.IDENTITY_APPROVE_SUCCESS,
                identityReviewService.approve(passengerIdentityId, currentUserService.currentUserId()));
    }

    @Operation(summary = "Reject identity verification",
            description = "RejectReason required. Source: UNI-103 Q6 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Rejected."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Missing reason (IDENTITY_REJECT_REASON_REQUIRED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Not PENDING (IDENTITY_NOT_PENDING).")
    })
    @PreAuthorize("hasAuthority('IDENTITY:REVIEW')")
    @PostMapping("/{passengerIdentityId}/reject")
    public ApiResponse<IdentityReviewResponse> reject(
            @PathVariable Long passengerIdentityId, @Valid @RequestBody RejectIdentityRequest request) {
        return ApiResponse.success(ResponseMessage.IDENTITY_REJECT_SUCCESS,
                identityReviewService.reject(
                        passengerIdentityId, currentUserService.currentUserId(), request.getRejectReason()));
    }
}
