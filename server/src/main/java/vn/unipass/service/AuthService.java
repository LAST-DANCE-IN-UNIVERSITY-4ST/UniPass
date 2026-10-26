package vn.unipass.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vn.unipass.dto.request.auth.ChangePasswordRequest;
import vn.unipass.dto.request.auth.EmailRequest;
import vn.unipass.dto.request.auth.LoginRequest;
import vn.unipass.dto.request.auth.OtpVerifyRequest;
import vn.unipass.dto.request.auth.PassengerRegisterRequest;
import vn.unipass.dto.request.auth.PassengerVerifyRequest;
import vn.unipass.dto.request.auth.ResetPasswordRequest;
import vn.unipass.dto.response.auth.CurrentUserResponse;
import vn.unipass.dto.response.auth.LoginResponse;

/**
 * Every flow behind AuthController: shared login with the staff OTP step, passenger sign-up, forgot password,
 * and the calls of a logged-in user.
 * Source: srs-01 UP-IAM-02, 04, 12, 13, 18, 21–28; UNI-11 Q44, Q48, Q80; UNI-13 Q64b, Q65–Q70, Q79.
 */
public interface AuthService {

    // ----- Login (UP-IAM-21, UP-IAM-24, UP-IAM-26) -----

    LoginResponse login(LoginRequest request, HttpServletRequest httpRequest, HttpServletResponse httpResponse);

    CurrentUserResponse verifyLoginOtp(OtpVerifyRequest request, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse);

    void resendLoginOtp(EmailRequest request);

    // ----- Passenger sign-up (UP-IAM-18) -----

    void register(PassengerRegisterRequest request);

    CurrentUserResponse verifyRegistration(PassengerVerifyRequest request, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse);

    void resendRegistrationOtp(EmailRequest request);

    // ----- Forgot password (UP-IAM-13) -----

    void requestPasswordReset(EmailRequest request);

    void verifyPasswordResetOtp(OtpVerifyRequest request);

    void resetPassword(ResetPasswordRequest request);

    // ----- Logged in (UP-IAM-04, UP-IAM-25, UP-IAM-27) -----

    CurrentUserResponse getCurrentUser();

    void logout(HttpServletRequest request);

    void changePassword(ChangePasswordRequest request, HttpServletRequest httpRequest);
}
