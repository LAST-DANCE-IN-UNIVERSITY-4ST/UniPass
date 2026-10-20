package vn.unipass.clearing.adapter.web.dto.request;

import jakarta.validation.constraints.NotBlank;

/** Body of POST /auth/sign-in: email (staff) or phone (passenger) and password. Source: srs-01 UP-IAM-02, SPECS P10, N10/P22. */
public record SignInRequest(@NotBlank String identifier, @NotBlank String password) {
}
