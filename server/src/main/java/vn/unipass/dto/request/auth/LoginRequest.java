package vn.unipass.dto.request.auth;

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
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @NotBlank(message = "PASSWORD_REQUIRED")
    String password;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
