package vn.unipass.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import vn.unipass.domain.auth.LoginAttempts;
import vn.unipass.domain.auth.OtpState;
import vn.unipass.domain.auth.SessionLifetime;

/**
 * Login limits and durations from .env. No field has a default, so a missing variable stops the server.
 * staffLoginOtpEnabled: true = staff log in with password then OTP (UP-IAM-21); false = demo mode, password only (UNI-76).
 * Source: srs-01 UP-IAM-12, 13, 14, 21, 22, 23, 24, 26; UNI-13 PLAN §3.2; UNI-76 SPECS Q1-Q10.
 */
@Validated
@ConfigurationProperties(prefix = "unipass.auth")
public record AuthProperties(
        @NotNull Duration staffSessionIdleTimeout,
        @NotNull Duration staffSessionMaxLifetime,
        @NotNull Duration passengerSessionMaxLifetime,
        @NotNull Boolean staffLoginOtpEnabled,
        @NotNull Duration otpTtl,
        @NotNull @Positive Integer otpMaxFailedAttempts,
        @NotNull Duration otpResendInterval,
        @NotNull Duration otpSendWindow,
        @NotNull @Positive Integer otpMaxSendsPerWindow,
        @NotNull @Positive Integer loginMaxFailedAttempts,
        @NotNull Duration loginLockDuration,
        @NotNull Duration passengerPendingReuseAfter,
        @NotEmpty List<String> corsAllowedOrigins,
        @NotNull String mailFrom) {

    // OTP limits for the domain rule (UP-IAM-13, UP-IAM-22).
    public OtpState.Rules otpRules() {
        return new OtpState.Rules(otpTtl, otpMaxFailedAttempts, otpResendInterval, otpSendWindow, otpMaxSendsPerWindow);
    }

    // Lock limits for the domain rule (UP-IAM-12).
    public LoginAttempts.Rules loginRules() {
        return new LoginAttempts.Rules(loginMaxFailedAttempts, loginLockDuration);
    }

    // Absolute session ages for the domain rule (UP-IAM-23, UP-IAM-24).
    public SessionLifetime sessionLifetime() {
        return new SessionLifetime(staffSessionMaxLifetime, passengerSessionMaxLifetime);
    }
}
