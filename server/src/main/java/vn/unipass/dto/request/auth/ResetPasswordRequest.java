package vn.unipass.dto.request.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.validator.password.StrongPassword;

/** Set a new password with the reset code: email, code, new password (srs-01 UP-IAM-13, UNI-13 Q79 (a)). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ResetPasswordRequest {

    // No @Email: the email is only looked up (UP-IAM-26).
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @NotBlank(message = "OTP_CODE_REQUIRED")
    @Pattern(regexp = "\\d{6}", message = "OTP_CODE_FORMAT")
    String code;

    // Checked before the code, so a weak password leaves the code usable (PLAN §4).
    @NotBlank(message = "PASSWORD_REQUIRED")
    @StrongPassword
    String newPassword;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
