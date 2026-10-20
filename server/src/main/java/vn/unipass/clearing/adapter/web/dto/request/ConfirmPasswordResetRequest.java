package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of POST /auth/password-resets/confirm: identifier, six-digit code and new password. Source: srs-01 UP-IAM-13, SPECS P10. */
public record ConfirmPasswordResetRequest(@NotBlank String identifier, @NotBlank @Pattern(regexp = "\\d{6}") String code,
        @NotBlank String newPassword) {
}
