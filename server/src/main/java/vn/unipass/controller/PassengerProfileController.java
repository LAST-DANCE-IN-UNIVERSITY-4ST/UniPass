package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.passenger.UpdatePassengerProfileRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerProfileService;

@Tag(name = "Passenger", description = "Passenger profile (UNI-100 Q3 a).")
@RestController
@RequestMapping("/passengers/me")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerProfileController {

    PassengerProfileService passengerProfileService;
    CurrentUserService currentUserService;

    @Operation(summary = "Update my profile (date of birth for entitlements)")
    @PatchMapping("/profile")
    public ApiResponse<Void> updateProfile(@Valid @RequestBody UpdatePassengerProfileRequest request) {
        passengerProfileService.updateDateOfBirth(currentUserService.currentUserId(), request.getDateOfBirth());
        return ApiResponse.success(ResponseMessage.UPDATE_PROFILE_SUCCESS, null);
    }
}
