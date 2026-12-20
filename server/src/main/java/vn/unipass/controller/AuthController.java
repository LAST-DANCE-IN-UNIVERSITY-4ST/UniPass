package vn.unipass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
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
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.AuthService;

/**
 * All login endpoints, shared by staff and passengers: the account found by email decides the path
 * (srs-01 UP-IAM-13, UP-IAM-26, Q80). Sign-up exists for passengers only (UP-IAM-17, UP-IAM-18).
 * Source: srs-01 UP-IAM-13, 14, 18, 21, 23, 24, 25, 26, 27; UNI-13 Q63, Q64b, Q73, Q79.
 */
@Tag(name = "Auth", description = "Login: log in with a server-side session, staff email OTP, passenger sign-up, password reset, current user.")
@RestController
@RequestMapping("/auth")
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthController {

    AuthService authService;
    String demoRegistrationEmail;

    public AuthController(AuthService authService,
            @Value("${MAIL_DEMO_REGISTRATION_EMAIL:}") String demoRegistrationEmail) {
        this.authService = authService;
        this.demoRegistrationEmail = demoRegistrationEmail.strip();
    }

    // Reject unsupported recipients before persisting a pending account. Never redirect another user's OTP.
    private void checkRegistrationEmail(String email) {
        if (!demoRegistrationEmail.isEmpty() && !demoRegistrationEmail.equalsIgnoreCase(email.strip())) {
            throw new AppException(ErrorCode.DEMO_REGISTRATION_EMAIL_ONLY);
        }
    }

    // Handle a failed delivery here, after the transactional service has rolled back account and OTP changes.
    @ExceptionHandler(MailException.class)
    public ResponseEntity<ApiResponse<Void>> otpDeliveryFailed(MailException failure) {
        log.warn("OTP delivery failed ({})", failure.getClass().getSimpleName());
        ErrorCode error = ErrorCode.OTP_DELIVERY_UNAVAILABLE;
        return ResponseEntity.status(error.getStatusCode()).body(ApiResponse.failure(error));
    }

    // ----- Login -----

    // Email and password. Staff: otpRequired = true and a LOGIN code is emailed (UP-IAM-21).
    // Passenger: logged in at once, user returned (UP-IAM-24). Shared endpoint (UP-IAM-26, Q80).
    @Operation(summary = "Log in with email and password",
            description = "One endpoint for staff and passengers (srs-01 UP-IAM-26). Staff: the answer has otpRequired = true, "
                    + "a LOGIN code is emailed and no session starts yet (UP-IAM-21). When AUTH_STAFF_LOGIN_OTP_ENABLED is false (demo mode, UNI-76), "
                    + "staff get the session cookie and the user at once, like a passenger. Passenger: the session cookie is set and the "
                    + "user is returned (UP-IAM-24). A wrong password increases the failed-login counter and locks the account "
                    + "after the limit in .env (UP-IAM-12).")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "A code was sent too recently, or too many codes were sent in the window (OTP_RESEND_TOO_SOON, OTP_SEND_LIMIT_EXCEEDED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unknown email or wrong password; the same answer for both (LOGIN_FAILED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The account is locked, disabled, or a passenger sign-up not yet verified (ACCOUNT_LOCKED, ACCOUNT_DISABLED, ACCOUNT_PENDING_VERIFICATION). Also a missing or wrong CSRF token.")
    })
    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        LoginResponse response = authService.login(request, httpRequest, httpResponse);
        return ApiResponse.success(Boolean.TRUE.equals(response.getOtpRequired())
                ? ResponseMessage.LOGIN_OTP_SENT
                : ResponseMessage.LOGIN_SUCCESS, response);
    }

    // Staff login step 2: the code creates the staff session (UP-IAM-21, UP-IAM-23).
    @Operation(summary = "Verify the staff login code",
            description = "Staff login step 2: a right LOGIN code before expiry starts the staff session and returns the user "
                    + "(srs-01 UP-IAM-21, UP-IAM-23). A wrong code counts on the code and on the account (UP-IAM-12). "
                    + "When AUTH_STAFF_LOGIN_OTP_ENABLED is false there is no code, so the answer is OTP_NOT_AVAILABLE (UNI-76).")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Wrong, expired, or no pending code (OTP_INVALID, OTP_EXPIRED, OTP_NOT_AVAILABLE)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "The staff account is no longer active (LOGIN_FAILED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "The account is locked or disabled (ACCOUNT_LOCKED, ACCOUNT_DISABLED). Also a missing or wrong CSRF token.")
    })
    @PostMapping("/login/verify-otp")
    public ApiResponse<CurrentUserResponse> verifyLoginOtp(@Valid @RequestBody OtpVerifyRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return ApiResponse.success(ResponseMessage.LOGIN_SUCCESS,
                authService.verifyLoginOtp(request, httpRequest, httpResponse));
    }

    // Resend button of the OTP screen; same answer whether a code was sent or not (UNI-13 Q64b).
    @Operation(summary = "Resend the staff login code",
            description = "Sends a new LOGIN code only when one is pending and the resend limits allow it. The answer is the same "
                    + "whether a mail was sent or not (srs-01 UP-IAM-22, UNI-13 Q64b). When AUTH_STAFF_LOGIN_OTP_ENABLED is false nothing is sent (UNI-76).")
    @SecurityRequirements
    @PostMapping("/login/resend-otp")
    public ApiResponse<Void> resendLoginOtp(@Valid @RequestBody EmailRequest request) {
        try {
            authService.resendLoginOtp(request);
        } catch (MailException failure) {
            // Preserve the same response for accounts with and without a pending code.
            log.warn("Login OTP resend failed ({})", failure.getClass().getSimpleName());
        }
        return ApiResponse.success(ResponseMessage.OTP_RESENT_IF_PENDING, null);
    }

    // ----- Passenger sign-up -----

    // Sign-up: full name, email, password; a REGISTER code is emailed (UP-IAM-18).
    @Operation(summary = "Sign up a passenger",
            description = "Creates a PENDING passenger account and emails a REGISTER code (srs-01 UP-IAM-18). The full name is "
                    + "not stored until the code is verified. A PENDING sign-up older than the reuse window in .env may sign up again.")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Weak password, or a code was sent too recently or too often (PASSWORD_POLICY_VIOLATION, OTP_RESEND_TOO_SOON, OTP_SEND_LIMIT_EXCEEDED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "The email belongs to an existing account (EMAIL_ALREADY_REGISTERED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The recipient is outside the demo email restriction."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The OTP could not be sent.")
    })
    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody PassengerRegisterRequest request) {
        checkRegistrationEmail(request.getEmail());
        authService.register(request);
        return ApiResponse.success(ResponseMessage.REGISTER_OTP_SENT, null);
    }

    // Sign-up code with the full name again; logs the passenger in at once (UP-IAM-18, Q48).
    @Operation(summary = "Verify the passenger sign-up code",
            description = "A right REGISTER code activates the account, grants the PASSENGER role, stores the full name sent again, "
                    + "and starts the passenger session (srs-01 UP-IAM-18, UP-IAM-24).")
    @SecurityRequirements
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No pending sign-up, or a wrong, expired or missing code (NO_PENDING_REGISTRATION, OTP_INVALID, OTP_EXPIRED, OTP_NOT_AVAILABLE).")
    )
    @PostMapping("/register/verify-otp")
    public ApiResponse<CurrentUserResponse> verifyRegistration(@Valid @RequestBody PassengerVerifyRequest request,
            HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        return ApiResponse.success(ResponseMessage.REGISTER_VERIFIED,
                authService.verifyRegistration(request, httpRequest, httpResponse));
    }

    // Resend the sign-up code (UP-IAM-22).
    @Operation(summary = "Resend the passenger sign-up code",
            description = "Sends a new REGISTER code to a PENDING passenger within the resend limits (srs-01 UP-IAM-22).")
    @SecurityRequirements
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "No pending sign-up, or a code was sent too recently or too often (NO_PENDING_REGISTRATION, OTP_RESEND_TOO_SOON, OTP_SEND_LIMIT_EXCEEDED)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "The recipient is outside the demo email restriction."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "The OTP could not be sent.")
    })
    @PostMapping("/register/resend-otp")
    public ApiResponse<Void> resendRegistrationOtp(@Valid @RequestBody EmailRequest request) {
        checkRegistrationEmail(request.getEmail());
        authService.resendRegistrationOtp(request);
        return ApiResponse.success(ResponseMessage.REGISTER_OTP_SENT, null);
    }

    // ----- Forgot password -----

    // Same answer whether the email exists or not (UP-IAM-13, Q66).
    @Operation(summary = "Request a password reset code",
            description = "Emails a RESET_PASSWORD code to an active staff or passenger account. The answer is the same whether "
                    + "the email exists, the account is inactive, or the send was refused (srs-01 UP-IAM-13, UNI-13 Q66).")
    @SecurityRequirements
    @PostMapping("/forgot-password")
    public ApiResponse<Void> forgotPassword(@Valid @RequestBody EmailRequest request) {
        try {
            authService.requestPasswordReset(request);
        } catch (MailException failure) {
            // Do not reveal whether the address belongs to an active account.
            log.warn("Password reset OTP delivery failed ({})", failure.getClass().getSimpleName());
        }
        return ApiResponse.success(ResponseMessage.RESET_OTP_SENT_IF_EXISTS, null);
    }

    // Checks the reset code before the new-password screen (UNI-13 Q79).
    @Operation(summary = "Check a password reset code",
            description = "Checks the RESET_PASSWORD code without using it, so the next screen can ask for the new password "
                    + "(UNI-13 Q79). A wrong code counts on the code only.")
    @SecurityRequirements
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Wrong, expired, or no pending code (OTP_INVALID, OTP_EXPIRED, OTP_NOT_AVAILABLE).")
    )
    @PostMapping("/forgot-password/verify-otp")
    public ApiResponse<Void> verifyResetOtp(@Valid @RequestBody OtpVerifyRequest request) {
        authService.verifyPasswordResetOtp(request);
        return ApiResponse.success(ResponseMessage.RESET_OTP_VALID, null);
    }

    // Sets the new password with the code (UP-IAM-13).
    @Operation(summary = "Reset the password with the code",
            description = "Uses the code once, sets the new password, opens the lock, resets the failure count and "
                    + "MustChangePassword, and deletes every session of the account (srs-01 UP-IAM-13, UP-IAM-25).")
    @SecurityRequirements
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Weak password, or a wrong, expired or missing code (PASSWORD_POLICY_VIOLATION, OTP_INVALID, OTP_EXPIRED, OTP_NOT_AVAILABLE).")
    )
    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.success(ResponseMessage.PASSWORD_RESET_SUCCESS, null);
    }

    // ----- Logged in -----

    // The logged-in user with roles and permissions valid now (UP-IAM-04, UP-IAM-09).
    @Operation(summary = "Get the current user",
            description = "Returns the logged-in user with the roles and permissions valid now (srs-01 UP-IAM-04, UP-IAM-09). "
                    + "Refused with 403 while the account must change its password (UP-IAM-23).")
    @ApiResponses(
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "The account of the session no longer exists (USER_NOT_FOUND).")
    )
    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> getCurrentUser() {
        return ApiResponse.success(ResponseMessage.GET_PROFILE_SUCCESS, authService.getCurrentUser());
    }

    // Deletes the session at once and clears the cookie (UP-IAM-25).
    @Operation(summary = "Log out",
            description = "Deletes the current session at once and clears the cookie; the old session ID is refused afterwards "
                    + "(srs-01 UP-IAM-25).")
    @PostMapping("/logout")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        authService.logout(request);
        return ApiResponse.success(ResponseMessage.LOGOUT_SUCCESS, null);
    }

    // Change password while logged in (UP-IAM-27); other sessions are deleted (UP-IAM-25).
    @Operation(summary = "Change the password",
            description = "Changes the password with the current one, clears MustChangePassword and deletes every other session "
                    + "of the account (srs-01 UP-IAM-25, UP-IAM-27).")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Wrong current password, new password equal to the current one, or a weak password (CURRENT_PASSWORD_INCORRECT, NEW_PASSWORD_SAME_AS_CURRENT, PASSWORD_POLICY_VIOLATION)."),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "The account of the session no longer exists (USER_NOT_FOUND).")
    })
    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest) {
        authService.changePassword(request, httpRequest);
        return ApiResponse.success(ResponseMessage.PASSWORD_CHANGED, null);
    }

    // ----- CSRF -----

    // Issues the CSRF token before the first state-changing call; the XSRF-TOKEN cookie carries the same raw value
    // that the web app sends back in X-XSRF-TOKEN (UP-IAM-14, UNI-13 Q73).
    @Operation(summary = "Get a CSRF token",
            description = "Issues the CSRF token before the first POST. The XSRF-TOKEN cookie carries the same raw value that "
                    + "the web app sends back in the X-XSRF-TOKEN header (srs-01 UP-IAM-14, UNI-13 Q73).")
    @SecurityRequirements
    @GetMapping("/csrf")
    public ApiResponse<CsrfTokenResponse> csrf(HttpServletRequest request, @Parameter(hidden = true) CsrfToken maskedToken) {
        DeferredCsrfToken deferred = (DeferredCsrfToken) request.getAttribute(DeferredCsrfToken.class.getName());
        CsrfToken token = deferred != null ? deferred.get() : maskedToken;
        return ApiResponse.success(ResponseMessage.CSRF_TOKEN_ISSUED,
                CsrfTokenResponse.builder().headerName(token.getHeaderName()).token(token.getToken()).build());
    }
}
