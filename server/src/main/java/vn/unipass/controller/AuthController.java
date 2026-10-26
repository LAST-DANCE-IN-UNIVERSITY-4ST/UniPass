package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.RegisterRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.auth.AuthResponse;
import vn.unipass.dto.response.auth.UserResponse;
import vn.unipass.service.AuthService;

@Tag(name = "Auth", description = "Chia & Duyệt (Clearing): register, log in, read the current profile.")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {

    AuthService authService;

    @Operation(summary = "Log in", description = "Checks the login identifier and password and returns an access token and a refresh token. A wrong password increases the failed-login counter.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed, or the identifier or password is wrong (LOGIN_FAILED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The account is locked or disabled (ACCOUNT_LOCKED).")
    })
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.success(ResponseMessage.LOGIN_SUCCESS, authService.login(request));
    }

    @Operation(summary = "Register a passenger account", description = "Creates an ACTIVE passenger account. The login identifier must be new.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation failed: identifier length or password length."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The login identifier is already used (USER_ALREADY_EXISTS).")
    })
    @PostMapping("/register")
    public ApiResponse<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.success(ResponseMessage.REGISTER_SUCCESS, authService.register(request));
    }

    @Operation(summary = "Get the current profile", description = "Returns the account of the bearer token. This path is open at the security filter, so the service itself rejects a missing token with 401.")
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "The account of the token no longer exists (USER_NOT_FOUND).")
    )
    @GetMapping("/me")
    public ApiResponse<UserResponse> getMyProfile() {
        return ApiResponse.success(ResponseMessage.GET_PROFILE_SUCCESS, authService.getMyProfile());
    }
}
