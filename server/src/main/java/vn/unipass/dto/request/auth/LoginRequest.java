package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Email and password for the one login endpoint of staff and passengers (srs-01 UP-IAM-21, UP-IAM-26, Q80). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginRequest {

    // No @Email: a non-email login such as "system" must read as a wrong password (srs-01 UP-IAM-26 v0.5).
    @Schema(description = "Login email of a staff or passenger account, at most 150 characters. Trimmed; case does not matter.",
            example = "passenger@unipass.local", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @Schema(description = "Account password.", format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PASSWORD_REQUIRED")
    String password;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
