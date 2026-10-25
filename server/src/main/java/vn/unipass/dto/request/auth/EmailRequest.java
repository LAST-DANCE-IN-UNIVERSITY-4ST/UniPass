package vn.unipass.dto.request.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Only an email: resend a code, forgot password (srs-01 UP-IAM-13, UP-IAM-22, UNI-13 Q64b). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EmailRequest {

    // No @Email: these calls only look an email up and answer the same for unknown values (UP-IAM-13, UP-IAM-26).
    @NotBlank(message = "EMAIL_REQUIRED")
    @Size(max = 150, message = "EMAIL_TOO_LONG")
    String email;

    // Trims both ends before validation (srs-01 UP-IAM-26).
    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }
}
