package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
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
    @Schema(description = "Account email, at most 150 characters. Trimmed; case does not matter.",
            example = "passenger@unipass.local", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @Schema(description = "The 6-digit reset code from the email.", example = "123456", pattern = "\\d{6}",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "OTP_CODE_REQUIRED")
    @Pattern(regexp = "\\d{6}", message = "OTP_CODE_FORMAT")
    String code;

    // Checked before the code, so a weak password leaves the code usable (PLAN §4).
    @Schema(description = "New password: 8 to 64 characters with an upper-case letter, a lower-case letter, a digit and a special character (srs-01 UP-IAM-28).",
            format = "password", minLength = 8, maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PASSWORD_REQUIRED")
    @StrongPassword
    String newPassword;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
