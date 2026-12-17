package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.passenger.UpdatePassengerProfileRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.passenger.PassengerProfileResponse;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.PassengerProfileService;

@Tag(name = "Passenger", description = "Passenger profile: read it, add, change or remove details (UNI-100 Q3 a, UNI-90).")
@RestController
@RequestMapping("/passengers/me")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerProfileController {

    PassengerProfileService passengerProfileService;
    CurrentUserService currentUserService;

    @Operation(summary = "My profile", description = "Name, date of birth, gender, login email, masked phone, language and verification level.")
    @GetMapping("/profile")
    public ApiResponse<PassengerProfileResponse> getProfile() {
        return ApiResponse.success(ResponseMessage.GET_PROFILE_SUCCESS, passengerProfileService.getProfile(currentUserService.currentUserId()));
    }

    @Operation(summary = "Add, change or remove my profile details",
            description = "Send only the fields to change: gender, phone, language, and the date of birth once. An empty phone or gender removes it.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Profile updated."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Nothing to update, or a value is not valid."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The date of birth is locked.")
    })
    @PatchMapping("/profile")
    public ApiResponse<PassengerProfileResponse> updateProfile(@Valid @RequestBody UpdatePassengerProfileRequest request) {
        return ApiResponse.success(ResponseMessage.UPDATE_PROFILE_SUCCESS,
                passengerProfileService.updateProfile(currentUserService.currentUserId(), request));
    }
}
