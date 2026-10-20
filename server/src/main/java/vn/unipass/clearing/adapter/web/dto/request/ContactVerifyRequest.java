package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of POST /auth/me/contacts/verify: the method being linked and the six-digit LINK_CONTACT code. Source: SPECS Q-A47. */
public record ContactVerifyRequest(@NotNull RegistrationMethodDto method,
        @NotBlank @Pattern(regexp = "\\d{6}") String code) {
}
