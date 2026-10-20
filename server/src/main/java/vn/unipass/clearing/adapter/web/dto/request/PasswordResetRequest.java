package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /auth/password-resets: the identifier that forgot its password. Source: srs-01 UP-IAM-13, SPECS P10. */
public record PasswordResetRequest(@NotBlank String identifier) {
}
