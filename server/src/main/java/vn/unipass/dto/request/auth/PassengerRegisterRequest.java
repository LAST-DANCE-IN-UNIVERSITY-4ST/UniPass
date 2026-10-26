package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.validator.password.StrongPassword;

/** Passenger sign-up form: full name, email, password (srs-01 UP-IAM-18, UNI-11 Q44). The name is not stored yet. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerRegisterRequest {

    @Schema(description = "Full name, at most 150 characters. Not stored until the code is verified.",
            example = "Nguyễn Văn A", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "FULL_NAME_REQUIRED")
    @Size(max = 150, message = "FULL_NAME_TOO_LONG")
    String fullName;

    @Schema(description = "Email of the new account, at most 150 characters. Must not belong to another account.",
            example = "passenger@unipass.local", format = "email", maxLength = 150, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "EMAIL_REQUIRED")
    @Email(message = "EMAIL_INVALID")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    @Schema(description = "New password: 8 to 64 characters with an upper-case letter, a lower-case letter, a digit and a special character (srs-01 UP-IAM-28).",
            format = "password", minLength = 8, maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PASSWORD_REQUIRED")
    @StrongPassword
    String password;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
