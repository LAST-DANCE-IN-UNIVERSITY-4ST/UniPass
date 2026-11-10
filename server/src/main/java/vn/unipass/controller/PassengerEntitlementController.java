package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerEntitlementApplicationService;

@Tag(name = "Entitlement", description = "Đo (Measure): passenger entitlement applications and catalog (UNI-102).")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerEntitlementController {

    PassengerEntitlementApplicationService passengerEntitlementApplicationService;
    CurrentUserService currentUserService;

    @Operation(summary = "List entitlement types that need evidence",
            description = "Returns catalog rows with RequiresEvidence and not AutoDerivedFromDob. Source: docs/database/03 §4.4; UNI-102 Q1 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Catalog list.")
    })
    @GetMapping("/entitlement-types")
    public ApiResponse<List<EntitlementTypeResponse>> listTypes() {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_TYPES_SUCCESS,
                passengerEntitlementApplicationService.listEvidenceRequiredTypes());
    }

    @Operation(summary = "List my entitlement applications",
            description = "History of the caller's applications including evidence metadata. Source: UNI-102 Q3 b.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application list."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "No passenger profile (USER_NOT_FOUND).")
    })
    @GetMapping("/passengers/me/entitlements")
    public ApiResponse<List<EntitlementApplicationResponse>> listMine() {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_LIST_SUCCESS,
                passengerEntitlementApplicationService.listMyApplications(currentUserService.currentUserId()));
    }

    @Operation(summary = "Download my entitlement evidence image",
            description = "Caller must own the application. Returns JPEG/PNG bytes.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Image bytes."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not the owner (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Missing application or evidence.")
    })
    @GetMapping("/passengers/me/entitlements/{passengerEntitlementId}/evidence/{evidenceId}/download")
    public ResponseEntity<Resource> downloadMine(
            @PathVariable UUID passengerEntitlementId, @PathVariable Long evidenceId) {
        DownloadedEvidence evidence = passengerEntitlementApplicationService.downloadMyEvidence(
                currentUserService.currentUserId(), passengerEntitlementId, evidenceId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Submit an entitlement application with one proof image",
            description = "Requires VerificationLevel EKYC_ID or COUNTER_VERIFIED. Updates FullName; DOB if unlocked; phone if empty. "
                    + "One PENDING of any type blocks a new submit. Two JPEG/PNG CCCD images (front + back), each max 5 MB. "
                    + "Source: docs/database/03 §4.1, §4.5, §4.6; UNI-102.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "PENDING application created."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Passenger or type missing."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Pending or active APPROVED already exists (ENTITLEMENT_PENDING_EXISTS / ENTITLEMENT_ACTIVE_EXISTS)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Verification, type, or image rule (ENTITLEMENT_VERIFICATION_REQUIRED / ENTITLEMENT_TYPE_NOT_APPLYABLE / ENTITLEMENT_EVIDENCE_IMAGE_ONLY).")
    })
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/passengers/me/entitlements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<EntitlementApplicationResponse> submit(
            @Parameter(description = "EntitlementCode from the catalog.") @RequestParam String entitlementCode,
            @Parameter(description = "Full name.") @RequestParam String fullName,
            @Parameter(description = "Date of birth (ISO).") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
            @Parameter(description = "Contact phone.") @RequestParam String phoneNumber,
            @Parameter(description = "School or issuer name (required for PRIORITY_STUDENT).") @RequestParam(required = false) String issuerName,
            @Parameter(description = "Student id or reference.") @RequestParam(required = false) String issuerReference,
            @Parameter(description = "CCCD front JPEG/PNG.") @RequestParam("photoFront") MultipartFile photoFront,
            @Parameter(description = "CCCD back JPEG/PNG.") @RequestParam("photoBack") MultipartFile photoBack) {
        EntitlementApplicationResponse data = passengerEntitlementApplicationService.submitApplication(
                currentUserService.currentUserId(),
                entitlementCode,
                fullName,
                dateOfBirth,
                phoneNumber,
                issuerName,
                issuerReference,
                photoFront,
                photoBack);
        return ApiResponse.<EntitlementApplicationResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.ENTITLEMENT_SUBMIT_SUCCESS.getMessage())
                .data(data)
                .build();
    }
}
