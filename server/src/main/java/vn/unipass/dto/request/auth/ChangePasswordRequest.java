package vn.unipass.dto.request.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.validator.password.StrongPassword;

/** Change password while logged in; the new password follows UP-IAM-28 (srs-01 UP-IAM-27). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ChangePasswordRequest {

    @Schema(description = "Current password.", format = "password", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PASSWORD_REQUIRED")
    String currentPassword;

    @Schema(description = "New password: 8 to 64 characters with an upper-case letter, a lower-case letter, a digit and a special character, different from the current one (srs-01 UP-IAM-27, UP-IAM-28).",
            format = "password", minLength = 8, maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PASSWORD_REQUIRED")
    @StrongPassword
    String newPassword;
}
