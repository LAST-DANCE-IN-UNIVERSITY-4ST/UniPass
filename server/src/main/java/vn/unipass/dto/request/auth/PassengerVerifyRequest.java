package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Sign-up code check; the screen sends the full name again (srs-01 UP-IAM-18, UNI-11 Q44). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerVerifyRequest {

    @Schema(description = "Email used at sign-up, at most 150 characters.",
            example = "passenger@unipass.local", format = "email", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "EMAIL_REQUIRED")
    @Email(message = "EMAIL_INVALID")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @Schema(description = "The 6-digit sign-up code from the email.", example = "123456", pattern = "\\d{6}",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "OTP_CODE_REQUIRED")
    @Pattern(regexp = "\\d{6}", message = "OTP_CODE_FORMAT")
    String code;

    @Schema(description = "Full name, sent again by the screen and stored now, at most 150 characters.",
            example = "Nguyễn Văn A", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "FULL_NAME_REQUIRED")
    @Size(max = 150, message = "FULL_NAME_TOO_LONG")
    String fullName;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
