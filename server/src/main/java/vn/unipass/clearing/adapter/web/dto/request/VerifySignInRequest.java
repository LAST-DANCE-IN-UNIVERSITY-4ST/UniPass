package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of POST /auth/sign-in/verify: staff identifier and the six-digit LOGIN code. Source: SPECS Q-A13.2, srs-01 UP-IAM-13. */
public record VerifySignInRequest(@NotBlank String identifier, @NotBlank @Pattern(regexp = "\\d{6}") String code) {
}
