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
import vn.unipass.dto.response.identity.PassengerIdentityStatusResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerIdentityApplicationService;

@Tag(name = "Identity", description = "Đo (Measure): passenger counter identity verification via ID photo (UNI-103).")
@RestController
@RequestMapping("/passengers/me/identity")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerIdentityController {

    PassengerIdentityApplicationService passengerIdentityApplicationService;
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

    @Operation(summary = "Submit CCCD photo for counter verification",
            description = "IdentityType fixed to CCCD. One JPEG/PNG max 5 MB. Keeps EMAIL_OTP until staff approve. "
                    + "Source: docs/database/03 §4.2; UNI-103 Q1 a, Q5 a, Q7 a, Q12 b.")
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
            @Parameter(description = "ID document photo (JPEG/PNG, max 5 MB).") @RequestPart("photo") MultipartFile photo) {
        return ApiResponse.success(ResponseMessage.IDENTITY_SUBMIT_SUCCESS,
                passengerIdentityApplicationService.submit(currentUserService.currentUserId(), idNumber, photo));
    }
}
