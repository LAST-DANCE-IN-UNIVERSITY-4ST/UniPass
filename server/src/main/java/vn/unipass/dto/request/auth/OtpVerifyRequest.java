package vn.unipass.dto.request.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Email and the 6-digit code: staff login step 2, password-reset code check (srs-01 UP-IAM-21, UNI-13 Q79). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OtpVerifyRequest {

    // No @Email: the email is only looked up (UP-IAM-26).
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @NotBlank(message = "OTP_CODE_REQUIRED")
    @Pattern(regexp = "\\d{6}", message = "OTP_CODE_FORMAT")
    String code;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
