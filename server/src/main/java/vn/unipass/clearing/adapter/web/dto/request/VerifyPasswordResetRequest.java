package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of POST /auth/password-resets/verify: the identifier typed at step 1 and the six-digit reset code. Source: srs-01 UP-IAM-13, SPECS §4.11 (B42). */
public record VerifyPasswordResetRequest(@NotBlank String identifier, @NotBlank @Pattern(regexp = "\\d{6}") String code) {
}
