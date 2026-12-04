package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.FileCacheProperties;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.identity.CccdOcrResponse;
import vn.unipass.dto.response.identity.PassengerIdentityApplicationResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.service.CccdOcrService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerConsentService;
import vn.unipass.service.PassengerIdentityApplicationService;

@Tag(name = "Identity", description = "Đo (Measure): passenger counter identity verification via ID photo (UNI-103).")
@RestController
@RequestMapping("/passengers/me/identity")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerIdentityController {

    PassengerIdentityApplicationService passengerIdentityApplicationService;
    CccdOcrService cccdOcrService;
    CurrentUserService currentUserService;
    PassengerConsentService passengerConsentService;
    FileCacheProperties fileCacheProperties;

    @Operation(summary = "Get my identity verification status",
            description = "Returns VerificationLevel and latest ReviewStatus. Source: UNI-103 Q4 a, Q10 a.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Status payload."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Passenger missing (USER_NOT_FOUND).")
    })
    @GetMapping
    public ApiResponse<PassengerIdentityStatusResponse> status() {
        return ApiResponse.success(ResponseMessage.IDENTITY_STATUS_SUCCESS,
                passengerIdentityApplicationService.getMyStatus(currentUserService.currentUserId()));
    }

    @Operation(summary = "List my identity applications",
            description = "History of the caller's identity rows including photo flags. Newest first.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Application list."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Passenger missing (USER_NOT_FOUND).")
    })
    @GetMapping("/history")
    public ApiResponse<List<PassengerIdentityApplicationResponse>> history() {
        return ApiResponse.success(ResponseMessage.IDENTITY_LIST_SUCCESS,
                passengerIdentityApplicationService.listMyApplications(currentUserService.currentUserId()));
    }

    @Operation(summary = "Download my identity CCCD photo",
            description = "Caller must own the identity row. side=front|back. Returns JPEG/PNG bytes with Cache-Control: private so the "
                    + "browser may keep the photo for a short time (UNI-86 Q12, Q14).")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Image bytes."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not the owner (UNAUTHORIZED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Missing identity or photo.")
    })
    @GetMapping("/{passengerIdentityId}/photo/download")
    public ResponseEntity<Resource> downloadMine(
            @PathVariable Long passengerIdentityId,
            @RequestParam(defaultValue = "front") String side) {
        DownloadedEvidence evidence = passengerIdentityApplicationService.downloadMyPhoto(
                currentUserService.currentUserId(), passengerIdentityId, side);
        // The browser may keep the photo for a short, private time so reopening it is instant (UNI-86 Q12 C, Q14).
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofSeconds(fileCacheProperties.privateMaxAgeSeconds())).cachePrivate())
                .contentType(MediaType.parseMediaType(evidence.contentType()))
                .contentLength(evidence.sizeBytes())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + evidence.fileName() + "\"")
                .body(evidence.resource());
    }

    @Operation(summary = "Submit CCCD front and back photos for counter verification",
            description = "IdentityType fixed to CCCD. Two JPEG/PNG images (front + back), each max 5 MB. "
                    + "Keeps EMAIL_OTP until staff approve. Source: docs/database/03 §4.2; UNI-103.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "PENDING identity created."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409",
                    description = "Already verified or pending (IDENTITY_ALREADY_VERIFIED / IDENTITY_PENDING_EXISTS)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422",
                    description = "Invalid photo (IDENTITY_PHOTO_INVALID).")
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<PassengerIdentityStatusResponse> submit(
            @Parameter(description = "CCCD number, 9 or 12 digits.") @RequestParam("idNumber") String idNumber,
            @Parameter(description = "CCCD front (JPEG/PNG/WEBP, max 5 MB).") @RequestPart("photoFront") MultipartFile photoFront,
            @Parameter(description = "CCCD back (JPEG/PNG/WEBP, max 5 MB).") @RequestPart("photoBack") MultipartFile photoBack,
            @Parameter(description = "True when the passenger ticked the privacy policy. Required (400 POLICY_CONSENT_REQUIRED).")
                    @RequestParam(value = "policyAccepted", required = false) Boolean policyAccepted,
            @Parameter(description = "Version of the policy that was shown, like 2026.1. Required.")
                    @RequestParam(value = "policyVersion", required = false) String policyVersion) {
        passengerConsentService.requirePrivacyConsent(policyAccepted, policyVersion);
        PassengerIdentityStatusResponse status = passengerIdentityApplicationService.submit(
                currentUserService.currentUserId(), idNumber, photoFront, photoBack);
        passengerConsentService.recordPrivacyConsent(currentUserService.currentUserId(), policyVersion);
        return ApiResponse.success(ResponseMessage.IDENTITY_SUBMIT_SUCCESS, status);
    }

    @Operation(summary = "OCR CCCD front and back photos",
            description = "Calls Gemini multimodal OCR and returns structured fields for form auto-fill. "
                    + "Requires GEMINI_API_KEY. Does not persist identity.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "OCR fields."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Invalid photo or OCR failed."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "OCR not configured or unavailable.")
    })
    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CccdOcrResponse> ocr(
            @Parameter(description = "CCCD front (JPEG/PNG, max 5 MB).") @RequestPart("photoFront") MultipartFile photoFront,
            @Parameter(description = "CCCD back (JPEG/PNG, max 5 MB).") @RequestPart("photoBack") MultipartFile photoBack) {
        // Auth via session (passenger). OCR key stays server-side.
        currentUserService.currentUserId();
        return ApiResponse.success(ResponseMessage.IDENTITY_OCR_SUCCESS, cccdOcrService.extract(photoFront, photoBack));
    }
}
