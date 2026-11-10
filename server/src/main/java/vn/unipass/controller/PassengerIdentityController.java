package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.identity.CccdOcrResponse;
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.service.CccdOcrService;
import vn.unipass.service.CurrentUserService;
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
            @Parameter(description = "CCCD front (JPEG/PNG, max 5 MB).") @RequestPart("photoFront") MultipartFile photoFront,
            @Parameter(description = "CCCD back (JPEG/PNG, max 5 MB).") @RequestPart("photoBack") MultipartFile photoBack) {
        return ApiResponse.success(ResponseMessage.IDENTITY_SUBMIT_SUCCESS,
                passengerIdentityApplicationService.submit(
                        currentUserService.currentUserId(), idNumber, photoFront, photoBack));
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
