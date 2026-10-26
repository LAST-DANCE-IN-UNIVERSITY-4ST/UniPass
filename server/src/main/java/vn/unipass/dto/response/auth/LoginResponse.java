package vn.unipass.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Result of the shared login: staff must type the emailed OTP next (otpRequired, no user yet);
 * a passenger is logged in at once (user set). Source: srs-01 UP-IAM-21, UP-IAM-24, UP-IAM-26, Q80.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LoginResponse {

    @Schema(description = "True for staff: a LOGIN code was emailed and must be sent to /auth/login/verify-otp. False for a passenger.")
    Boolean otpRequired;
    @Schema(description = "The logged-in passenger. Absent when otpRequired is true.")
    CurrentUserResponse user;
}
