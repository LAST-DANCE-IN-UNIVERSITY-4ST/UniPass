package vn.unipass.clearing.adapter.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.clearing.adapter.web.dto.request.PassengerProfileRequest;
import vn.unipass.clearing.adapter.web.dto.response.PassengerProfileResponse;
import vn.unipass.clearing.adapter.web.mapper.AuthWebMapper;
import vn.unipass.clearing.api.AuthZ;
import vn.unipass.clearing.application.usecase.GetPassengerProfile;
import vn.unipass.clearing.application.usecase.SavePassengerProfile;
import vn.unipass.config.OpenApiConfig;

/** Sign-up step 4 and later edits of the passenger's own profile. Source: SPECS Q-A41, Q-A44, Q-A49. */
@RestController
@RequestMapping("/auth/me/profile")
@Tag(name = "Passenger profile", description = "The signed-in passenger's own profile")
public class PassengerProfileController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final GetPassengerProfile getProfile;
    private final SavePassengerProfile saveProfile;
    private final AuthZ authZ;

    /** Wires the two use cases and AuthZ. Source: rule unipass-spring-boot (Web). */
    public PassengerProfileController(GetPassengerProfile getProfile, SavePassengerProfile saveProfile, AuthZ authZ) {
        this.getProfile = getProfile;
        this.saveProfile = saveProfile;
        this.authZ = authZ;
    }

    /** The passenger's profile. Source: Q-A44. */
    @GetMapping
    @Operation(summary = "Read my passenger profile", security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "Profile")
    @ApiResponse(responseCode = "401", description = "TOKEN_INVALID or SESSION_REPLACED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "NOT_A_PASSENGER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "PROFILE_NOT_FOUND: not saved yet", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public PassengerProfileResponse get() {
        return AuthWebMapper.toResponse(getProfile.get(authZ.currentUser().accountId()));
    }

    /** Creates the profile the first time, updates it afterwards. Source: Q-A36, Q-A41, Q-A44. */
    @PutMapping
    @Operation(summary = "Save my passenger profile (step 4)",
            description = "Full name and date of birth are required; gender (MALE, FEMALE, OTHER) and preferred language "
                    + "(vi, en, id; default vi) are optional. The first call creates the profile, later calls update it. "
                    + "Email and phone come from the registration and linked contacts and cannot be set here.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "Profile saved")
    @ApiResponse(responseCode = "400", description = "INVALID_PROFILE with the wrong field", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "TOKEN_INVALID or SESSION_REPLACED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "NOT_A_PASSENGER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public PassengerProfileResponse save(@RequestBody PassengerProfileRequest request) {
        return AuthWebMapper.toResponse(
                saveProfile.save(authZ.currentUser().accountId(), AuthWebMapper.toDomain(request)));
    }
}
