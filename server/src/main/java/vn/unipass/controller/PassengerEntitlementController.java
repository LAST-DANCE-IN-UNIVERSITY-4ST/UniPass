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
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.entitlement.EntitlementApplicationResponse;
import vn.unipass.dto.response.entitlement.EntitlementOcrResponse;
import vn.unipass.dto.response.entitlement.EntitlementTypeResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EntitlementOcrService;
import vn.unipass.service.PassengerConsentService;
import vn.unipass.service.PassengerEntitlementApplicationService;

@Tag(name = "Entitlement", description = "Đo (Measure): passenger entitlement applications and catalog (UNI-102).")
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerEntitlementController {

    PassengerEntitlementApplicationService passengerEntitlementApplicationService;
    EntitlementOcrService entitlementOcrService;
    CurrentUserService currentUserService;
    PassengerConsentService passengerConsentService;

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

    @Operation(summary = "Open the senior face-photo file for staff",
            description = "Rider aged 60 or older with a filed citizen ID. No paper proof. Returns the pending FREE_ELDERLY application the face photo is stored on.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Pending or already approved senior application."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Not a senior, or the citizen ID is not filed (ENTITLEMENT_SENIOR_ONLY).")
    })
    @PostMapping("/passengers/me/entitlements/senior-face")
    public ApiResponse<EntitlementApplicationResponse> openSeniorFace() {
        return ApiResponse.success(ResponseMessage.ENTITLEMENT_SUBMIT_SUCCESS,
                passengerEntitlementApplicationService.openSeniorFaceReview(currentUserService.currentUserId()));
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

    @Operation(summary = "Get a signed URL of my entitlement evidence image",
            description = "Caller must own the application. Returns a short-lived URL the browser opens directly on the file store. Source: UNI-86 Q12.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "The signed URL and when it expires."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not the owner (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Missing application or evidence (EVIDENCE_NOT_FOUND)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The file store did not answer in time (EVIDENCE_STORAGE_UNAVAILABLE).")
    })
    @GetMapping("/passengers/me/entitlements/{passengerEntitlementId}/evidence/{evidenceId}/download-url")
    public ApiResponse<EvidenceUrlResponse> myEvidenceUrl(
            @PathVariable UUID passengerEntitlementId, @PathVariable Long evidenceId) {
        return ApiResponse.success(ResponseMessage.EVIDENCE_URL_SUCCESS,
                passengerEntitlementApplicationService.myEvidenceUrl(
                        currentUserService.currentUserId(), passengerEntitlementId, evidenceId));
    }

    @Operation(summary = "OCR entitlement proof image(s)",
            description = "Gemini multimodal parse into form fields for the given entitlementCode. Optional second image for FREE_POOR. "
                    + "Requires GEMINI_API_KEY. AI never writes money amounts.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Structured OCR fields."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "OCR failed or bad image."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "OCR not configured or unavailable.")
    })
    @PostMapping(value = "/passengers/me/entitlements/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<EntitlementOcrResponse> ocr(
            @Parameter(description = "EntitlementCode from the catalog.") @RequestParam String entitlementCode,
            @Parameter(description = "Primary proof JPEG/PNG/WEBP.") @RequestParam("photoEvidence") MultipartFile photoEvidence,
            @Parameter(description = "Optional second page (FREE_POOR).") @RequestParam(value = "photoExtra", required = false)
                    MultipartFile photoExtra) {
        return ApiResponse.success(
                ResponseMessage.ENTITLEMENT_OCR_SUCCESS,
                entitlementOcrService.extract(entitlementCode, photoEvidence, photoExtra));
    }

    @Operation(summary = "Submit an entitlement application with proof image(s)",
            description = "Requires VerificationLevel EKYC_ID or COUNTER_VERIFIED. Updates FullName; DOB if unlocked; phone if empty. "
                    + "One PENDING of any type blocks a new submit. Primary JPEG/PNG proof max 5 MB; optional photoExtra for FREE_POOR. "
                    + "DocumentType follows 03 §4.6 (STUDENT_CARD, POOR_HOUSEHOLD_CERT, …). Source: LOCAL-ENT-01.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "PENDING application created."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Passenger or type missing."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Pending or active APPROVED already exists (ENTITLEMENT_PENDING_EXISTS / ENTITLEMENT_ACTIVE_EXISTS)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Verification, type, or image rule (ENTITLEMENT_VERIFICATION_REQUIRED / ENTITLEMENT_TYPE_NOT_APPLYABLE / ENTITLEMENT_EVIDENCE_IMAGE_ONLY), or the old proof cannot be reused (ENTITLEMENT_REUSE_INVALID).")
    })
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(value = "/passengers/me/entitlements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<EntitlementApplicationResponse> submit(
            @Parameter(description = "EntitlementCode from the catalog.") @RequestParam String entitlementCode,
            @Parameter(description = "Full name. May be left out only with reuseFromEntitlementId.") @RequestParam(required = false) String fullName,
            @Parameter(description = "Date of birth (ISO). May be left out only with reuseFromEntitlementId.") @RequestParam(required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
            @Parameter(description = "Contact phone. May be left out only with reuseFromEntitlementId.") @RequestParam(required = false) String phoneNumber,
            @Parameter(description = "School / UBND / company name.") @RequestParam(required = false) String issuerName,
            @Parameter(description = "Student id, certificate number, or employee code.") @RequestParam(required = false)
                    String issuerReference,
            @Parameter(description = "Expiry printed on the proof (student card / worker confirm / …).")
                    @RequestParam(required = false) String documentExpiry,
            @Parameter(description = "Primary proof JPEG/PNG/WEBP. May be left out only with reuseFromEntitlementId when the old proof passed.")
                    @RequestParam(value = "photoEvidence", required = false) MultipartFile photoEvidence,
            @Parameter(description = "Optional second page (FREE_POOR).") @RequestParam(value = "photoExtra", required = false)
                    MultipartFile photoExtra,
            @Parameter(description = "True when the passenger ticked the privacy policy. Required (400 POLICY_CONSENT_REQUIRED).")
                    @RequestParam(value = "policyAccepted", required = false) Boolean policyAccepted,
            @Parameter(description = "Version of the policy that was shown, like 2026.1. Required.")
                    @RequestParam(value = "policyVersion", required = false) String policyVersion,
            @Parameter(description = "The passenger's rejected application whose passed parts are copied. UNI-97 SPECS §4.18 Q129.")
                    @RequestParam(value = "reuseFromEntitlementId", required = false) UUID reuseFromEntitlementId) {
        passengerConsentService.requirePrivacyConsent(policyAccepted, policyVersion);
        EntitlementApplicationResponse data = passengerEntitlementApplicationService.submitApplication(
                currentUserService.currentUserId(),
                entitlementCode,
                fullName,
                dateOfBirth,
                phoneNumber,
                issuerName,
                issuerReference,
                documentExpiry,
                photoEvidence,
                photoExtra,
                reuseFromEntitlementId);
        passengerConsentService.recordPrivacyConsent(currentUserService.currentUserId(), policyVersion);
        return ApiResponse.<EntitlementApplicationResponse>builder()
                .code(HttpStatus.CREATED.value())
                .message(ResponseMessage.ENTITLEMENT_SUBMIT_SUCCESS.getMessage())
                .data(data)
                .build();
    }
}
