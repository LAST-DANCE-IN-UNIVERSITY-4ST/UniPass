package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of POST /auth/registrations/verify (sign-up step 3): method, identifier and the six-digit REGISTER code. Source: srs-01 UP-IAM-18, SPECS Q-A44. */
public record VerifyRegistrationRequest(@NotNull RegistrationMethodDto method, @NotBlank String identifier,
        @NotBlank @Pattern(regexp = "\\d{6}") String code) {
}
