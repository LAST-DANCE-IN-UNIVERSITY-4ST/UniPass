package vn.unipass.clearing.adapter.web.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.function.Supplier;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.unipass.clearing.adapter.persistence.UniqueViolations;
import vn.unipass.clearing.adapter.web.dto.request.ConfirmPasswordResetRequest;
import vn.unipass.clearing.adapter.web.dto.request.PasswordResetRequest;
import vn.unipass.clearing.adapter.web.dto.request.RegistrationRequest;
import vn.unipass.clearing.adapter.web.dto.request.SignInRequest;
import vn.unipass.clearing.adapter.web.dto.request.VerifyPasswordResetRequest;
import vn.unipass.clearing.adapter.web.dto.request.VerifyRegistrationRequest;
import vn.unipass.clearing.adapter.web.dto.request.VerifySignInRequest;
import vn.unipass.clearing.adapter.web.dto.response.CurrentUserResponse;
import vn.unipass.clearing.adapter.web.dto.response.OtpSentResponse;
import vn.unipass.clearing.adapter.web.dto.response.ResetTokenResponse;
import vn.unipass.clearing.adapter.web.dto.response.SignInResponse;
import vn.unipass.clearing.adapter.web.mapper.AuthWebMapper;
import vn.unipass.clearing.api.AuthZ;
import vn.unipass.clearing.application.port.ResetTokenService.ResetToken;
import vn.unipass.clearing.application.usecase.CompleteStaffSignIn;
import vn.unipass.clearing.application.usecase.RegisterPassenger;
import vn.unipass.clearing.application.usecase.RequestPasswordReset;
import vn.unipass.clearing.application.usecase.ResetPassword;
import vn.unipass.clearing.application.usecase.StartSignIn;
import vn.unipass.clearing.application.usecase.VerifyPassengerRegistration;
import vn.unipass.clearing.application.usecase.VerifyPasswordReset;
import vn.unipass.clearing.domain.error.IdentifierTaken;
import vn.unipass.config.OpenApiConfig;

/**
 * HTTP surface of sign-in, password reset, registration and the current user; the OpenAPI text is English (Q-A26).
 * Source: SPECS P10, P18, §4.4, srs-01 UP-IAM-02..21.
 */
@RestController
@RequestMapping("/auth")
@Tag(name = "Authentication", description = "Sign-in, password reset, passenger registration and the current user")
public class AuthController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final StartSignIn startSignIn;
    private final CompleteStaffSignIn completeStaffSignIn;
    private final RequestPasswordReset requestPasswordReset;
    private final VerifyPasswordReset verifyPasswordReset;
    private final ResetPassword resetPassword;
    private final RegisterPassenger registerPassenger;
    private final VerifyPassengerRegistration verifyPassengerRegistration;
    private final AuthZ authZ;

    /** Wires one use case per endpoint. Source: rule unipass-spring-boot (Web). */
    public AuthController(StartSignIn startSignIn, CompleteStaffSignIn completeStaffSignIn,
            RequestPasswordReset requestPasswordReset, VerifyPasswordReset verifyPasswordReset,
            ResetPassword resetPassword, RegisterPassenger registerPassenger,
            VerifyPassengerRegistration verifyPassengerRegistration, AuthZ authZ) {
        this.startSignIn = startSignIn;
        this.completeStaffSignIn = completeStaffSignIn;
        this.requestPasswordReset = requestPasswordReset;
        this.verifyPasswordReset = verifyPasswordReset;
        this.resetPassword = resetPassword;
        this.registerPassenger = registerPassenger;
        this.verifyPassengerRegistration = verifyPassengerRegistration;
        this.authZ = authZ;
    }

    /** Password step: staff get otpRequired, passengers get the token. Source: UP-IAM-02, UP-IAM-12, Q-A13.2, N4. */
    @PostMapping("/sign-in")
    @Operation(summary = "Sign in with identifier and password",
            description = "Staff use their email; a correct password mails a 6-digit OTP and returns otpRequired=true. "
                    + "Passengers use the email or phone they registered with, or a verified linked one, and receive "
                    + "the access token directly. Five wrong passwords in a row lock the account for 15 minutes.")
    @ApiResponse(responseCode = "200", description = "OTP sent (staff) or signed in (passenger)")
    @ApiResponse(responseCode = "400", description = "Malformed request", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "WRONG_PASSWORD, with remainingAttempts for a known account", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "ACCOUNT_PENDING (registration not verified) or ACCOUNT_DISABLED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "423", description = "ACCOUNT_LOCKED, with lockedUntil (Asia/Ho_Chi_Minh)", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "OTP_RESEND_TOO_SOON: a code was sent less than 60 seconds ago", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public SignInResponse signIn(@Valid @RequestBody SignInRequest request) {
        return AuthWebMapper.toResponse(startSignIn.signIn(request.identifier(), request.password()));
    }

    /** Staff OTP step: returns the token. Source: Q-A13.2, UP-IAM-14. */
    @PostMapping("/sign-in/verify")
    @Operation(summary = "Complete staff sign-in with the mail OTP",
            description = "The code is valid for 3 minutes and once only; five wrong codes cancel it. "
                    + "Signing in again on another device ends the previous session.")
    @ApiResponse(responseCode = "200", description = "Signed in; returns the access token (15 minutes)")
    @ApiResponse(responseCode = "400", description = "OTP_WRONG (with remainingAttempts), OTP_EXPIRED or OTP_NOT_PENDING", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "ACCOUNT_DISABLED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "423", description = "ACCOUNT_LOCKED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public SignInResponse verifySignIn(@Valid @RequestBody VerifySignInRequest request) {
        return AuthWebMapper.toResponse(completeStaffSignIn.verify(request.identifier(), request.code()));
    }

    /** Sends a reset code; the answer is the same whether or not the account exists. Source: UP-IAM-13, P10. */
    @PostMapping("/password-resets")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Request a password reset code",
            description = "Sends a 6-digit code valid for 3 minutes through the channel of the address typed (email or "
                    + "SMS; staff always by email). The answer is always 202, whether or not the account exists. A repeat "
                    + "within 60 seconds sends nothing and the earlier code stays valid; the app counts down 60 seconds "
                    + "before offering a resend.")
    @ApiResponse(responseCode = "202", description = "Accepted")
    @ApiResponse(responseCode = "400", description = "Malformed request", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public void requestPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        requestPasswordReset.request(request.identifier());
    }

    /** Forgot password step 2: a correct code returns a reset token; the password is not changed yet. Source: UP-IAM-13, B42. */
    @PostMapping("/password-resets/verify")
    @Operation(summary = "Verify the password reset code",
            description = "Send the identifier typed at the request step and the 6-digit code. The code is valid for "
                    + "3 minutes and once only; five wrong codes cancel it. A correct code returns a reset token, valid "
                    + "for PASSWORD_RESET_TOKEN_TTL_MINUTES (default 10), for the new password step.")
    @ApiResponse(responseCode = "200", description = "Code correct; returns the reset token and its expiry")
    @ApiResponse(responseCode = "400", description = "OTP_WRONG (with remainingAttempts), OTP_EXPIRED or OTP_NOT_PENDING", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResetTokenResponse verifyPasswordReset(@Valid @RequestBody VerifyPasswordResetRequest request) {
        ResetToken token = verifyPasswordReset.verify(request.identifier(), request.code());
        return new ResetTokenResponse(token.value(), token.expiresAt());
    }

    /** Forgot password step 3: the reset token and the new password. Source: UP-IAM-13, N2, B43, Q-A52. */
    @PostMapping("/password-resets/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Set a new password with the reset token",
            description = "The new password needs at least 8 characters with a lowercase letter, an uppercase letter, "
                    + "a digit and a special character; a weak password keeps the token usable. The token works once. "
                    + "Success also unlocks the account.")
    @ApiResponse(responseCode = "204", description = "Password changed")
    @ApiResponse(responseCode = "400", description = "WEAK_PASSWORD or malformed request", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "401", description = "RESET_TOKEN_INVALID: expired, already used or not a reset token; start again", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "CONCURRENT_UPDATE: the same token was confirmed at the same moment by another request", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public void confirmPasswordReset(@Valid @RequestBody ConfirmPasswordResetRequest request) {
        resetPassword.reset(request.resetToken(), request.newPassword());
    }

    /** Sign-up steps 1–2: method, email or phone, and password; the code goes through that channel. Source: UP-IAM-18, Q-A39, Q-A45. */
    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Register a passenger (steps 1-2)",
            description = "Choose EMAIL or PHONE, give that address and a password. The 6-digit code goes to the same "
                    + "channel (dev: Mailpit, subject [EMAIL] or [SMS]). The address becomes the sign-in identifier. "
                    + "An address already used by another account is refused. Never creates staff accounts.")
    @ApiResponse(responseCode = "202", description = "Code sent; returns its expiry")
    @ApiResponse(responseCode = "400", description = "INVALID_EMAIL, INVALID_PHONE_NUMBER, WEAK_PASSWORD or malformed request", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "IDENTIFIER_TAKEN: the email or phone is already used", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "OTP_RESEND_TOO_SOON", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public OtpSentResponse register(@Valid @RequestBody RegistrationRequest request) {
        return new OtpSentResponse(identifierTakenOnRace(() -> registerPassenger.register(
                AuthWebMapper.toDomain(request.method()), request.identifier(), request.password())));
    }

    /** Sign-up step 3: the code activates the account and signs the passenger in. Source: UP-IAM-18, Q-A44. */
    @PostMapping("/registrations/verify")
    @Operation(summary = "Verify a passenger registration (step 3)",
            description = "The correct code activates the account, grants the PASSENGER role and returns an access "
                    + "token, so the app can continue to the profile step (PUT /auth/me/profile). The profile can also "
                    + "be completed later.")
    @ApiResponse(responseCode = "200", description = "Account active; returns the access token")
    @ApiResponse(responseCode = "400", description = "OTP_WRONG, OTP_EXPIRED, OTP_NOT_PENDING, INVALID_EMAIL or INVALID_PHONE_NUMBER", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "IDENTIFIER_TAKEN: another account took the address meanwhile", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public SignInResponse verifyRegistration(@Valid @RequestBody VerifyRegistrationRequest request) {
        return AuthWebMapper.toResponse(identifierTakenOnRace(() -> verifyPassengerRegistration.verify(
                AuthWebMapper.toDomain(request.method()), request.identifier(), request.code())));
    }

    /**
     * Runs a sign-up call; when its commit hits the login-identifier or verified-address unique index because another
     * account took the address meanwhile, answers IDENTIFIER_TAKEN (409) instead of 500. Source: SPECS §4.12 (B47).
     */
    private static <T> T identifierTakenOnRace(Supplier<T> call) {
        try {
            return call.get();
        } catch (DataIntegrityViolationException failure) {
            if (UniqueViolations.isAddressTaken(failure)) {
                throw new IdentifierTaken();
            }
            throw failure;
        }
    }

    /** The signed-in user with effective roles and organization. Source: SPECS B36. */
    @GetMapping("/me")
    @Operation(summary = "Current user",
            description = "Account, user type, effective roles and staff organization of the access token.",
            security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH))
    @ApiResponse(responseCode = "200", description = "Current user")
    @ApiResponse(responseCode = "401", description = "TOKEN_INVALID (missing, invalid or expired) or SESSION_REPLACED (signed in on another device)", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "403", description = "ACCOUNT_DISABLED", content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public CurrentUserResponse me() {
        return AuthWebMapper.toResponse(authZ.currentUser());
    }
}
