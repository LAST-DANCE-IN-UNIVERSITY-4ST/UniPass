package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Body of POST /auth/me/contacts: the method the account lacks and the address to link. Source: SPECS Q-A47. */
public record ContactLinkRequest(@NotNull RegistrationMethodDto method, @NotBlank String identifier) {
}
