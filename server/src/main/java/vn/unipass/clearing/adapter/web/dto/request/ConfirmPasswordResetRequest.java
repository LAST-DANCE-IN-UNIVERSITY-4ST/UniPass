package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /auth/password-resets/confirm: the reset token from the verify step and the new password. Source: srs-01 UP-IAM-13, SPECS §4.11 (B43). */
public record ConfirmPasswordResetRequest(@NotBlank String resetToken, @NotBlank String newPassword) {
}
