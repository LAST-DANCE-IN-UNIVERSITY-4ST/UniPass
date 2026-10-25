package vn.unipass.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DeferredCsrfToken;
import org.springframework.web.bind.annotation.*;
import vn.unipass.constant.ResponseMessage;
import vn.unipass.dto.request.auth.ChangePasswordRequest;
import vn.unipass.dto.request.auth.EmailRequest;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.OtpVerifyRequest;
import vn.unipass.dto.request.auth.PassengerRegisterRequest;
import vn.unipass.dto.request.auth.PassengerVerifyRequest;
import vn.unipass.dto.request.auth.ResetPasswordRequest;
import vn.unipass.dto.response.ApiResponse;
import vn.unipass.dto.response.auth.CsrfTokenResponse;
import vn.unipass.dto.response.auth.CurrentUserResponse;
import vn.unipass.dto.response.auth.LoginResponse;
import vn.unipass.service.AuthService;

/**
 * All login endpoints, shared by staff and passengers: the account found by email decides the path
 * (srs-01 UP-IAM-13, UP-IAM-26, Q80). Sign-up exists for passengers only (UP-IAM-17, UP-IAM-18).
 * Source: srs-01 UP-IAM-13, 14, 18, 21, 23, 24, 25, 26, 27; UNI-13 Q63, Q64b, Q73, Q79.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {

    AuthService authService;

    // ----- Login -----

    // Email and password. Staff: otpRequired = true and a LOGIN code is emailed (UP-IAM-21).
    // Passenger: logged in at once, user returned (UP-IAM-24). Shared endpoint (UP-IAM-26, Q80).
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        LoginResponse response = authService.login(request, httpRequest, httpResponse);
        return ApiResponse.success(Boolean.TRUE.equals(response.getOtpRequired())
                ? ResponseMessage.LOGIN_OTP_SENT
                : ResponseMessage.LOGIN_SUCCESS, response);
    }

    // Staff login step 2: the code creates the staff session (UP-IAM-21, UP-IAM-23).
    @PostMapping("/login/verify-otp")
    public ApiResponse<CurrentUserResponse> verifyLoginOtp(@Valid @RequestBody OtpVerifyRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return ApiResponse.success(ResponseMessage.LOGIN_SUCCESS,
                authService.verifyLoginOtp(request, httpRequest, httpResponse));
    }

    // Resend button of the OTP screen; same answer whether a code was sent or not (UNI-13 Q64b).
    @PostMapping("/login/resend-otp")
    public ApiResponse<Void> resendLoginOtp(@Valid @RequestBody EmailRequest request) {
        authService.resendLoginOtp(request);
        return ApiResponse.success(ResponseMessage.OTP_RESENT_IF_PENDING, null);
    }

    // ----- Passenger sign-up -----

    // Sign-up: full name, email, password; a REGISTER code is emailed (UP-IAM-18).
    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody PassengerRegisterRequest request) {
        authService.register(request);
        return ApiResponse.success(ResponseMessage.REGISTER_OTP_SENT, null);
    }

    // Sign-up code with the full name again; logs the passenger in at once (UP-IAM-18, Q48).
    @PostMapping("/register/verify-otp")
    public ApiResponse<CurrentUserResponse> verifyRegistration(@Valid @RequestBody PassengerVerifyRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return ApiResponse.success(ResponseMessage.REGISTER_VERIFIED,
                authService.verifyRegistration(request, httpRequest, httpResponse));
    }

    // Resend the sign-up code (UP-IAM-22).
    @PostMapping("/register/resend-otp")
    public ApiResponse<Void> resendRegistrationOtp(@Valid @RequestBody EmailRequest request) {
        authService.resendRegistrationOtp(request);
        return ApiResponse.success(ResponseMessage.REGISTER_OTP_SENT, null);
    }

    // ----- Forgot password -----

    // Same answer whether the email exists or not (UP-IAM-13, Q66).
    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        authService.requestPasswordReset(request);
        return ApiResponse.success(ResponseMessage.RESET_OTP_SENT_IF_EXISTS, null);
    }

    // Checks the reset code before the new-password screen (UNI-13 Q79).
    @PostMapping("/forgot-password/verify-otp")
    public ApiResponse<Void> verifyResetOtp(@Valid @RequestBody OtpVerifyRequest request) {
        authService.verifyPasswordResetOtp(request);
        return ApiResponse.success(ResponseMessage.RESET_OTP_VALID, null);
    }

    // Sets the new password with the code (UP-IAM-13).
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.success(ResponseMessage.PASSWORD_RESET_SUCCESS, null);
    }

    // ----- Logged in -----

    // The logged-in user with roles and permissions valid now (UP-IAM-04, UP-IAM-09).
    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> getCurrentUser() {
        return ApiResponse.success(ResponseMessage.GET_PROFILE_SUCCESS, authService.getCurrentUser());
    }

    // Deletes the session at once and clears the cookie (UP-IAM-25).
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(request);
        return ApiResponse.success(ResponseMessage.LOGOUT_SUCCESS, null);
    }

    // Change password while logged in (UP-IAM-27); other sessions are deleted (UP-IAM-25).
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest) {
        authService.changePassword(request, httpRequest);
        return ApiResponse.success(ResponseMessage.PASSWORD_CHANGED, null);
    }

    // ----- CSRF -----

    // Issues the CSRF token before the first state-changing call; the XSRF-TOKEN cookie carries the same raw value
    // that the web app sends back in X-XSRF-TOKEN (UP-IAM-14, UNI-13 Q73).
    @GetMapping("/csrf")
    public ApiResponse<CsrfTokenResponse> csrf(HttpServletRequest request, CsrfToken maskedToken) {
        DeferredCsrfToken deferred = (DeferredCsrfToken) request.getAttribute(DeferredCsrfToken.class.getName());
        CsrfToken token = deferred != null ? deferred.get() : maskedToken;
        return ApiResponse.success(ResponseMessage.CSRF_TOKEN_ISSUED,
                CsrfTokenResponse.builder().headerName(token.getHeaderName()).token(token.getToken()).build());
    }
}
