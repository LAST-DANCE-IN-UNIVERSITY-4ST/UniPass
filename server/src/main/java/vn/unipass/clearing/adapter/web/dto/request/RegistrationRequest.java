package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Body of POST /auth/registrations (sign-up steps 1–2): method, email or phone, and password. There is no user-type field,
 * so the API cannot create STAFF. Source: srs-01 UP-IAM-17, UP-IAM-18, SPECS Q-A39.
 */
public record RegistrationRequest(@NotNull RegistrationMethodDto method, @NotBlank String identifier,
        @NotBlank String password) {
}
