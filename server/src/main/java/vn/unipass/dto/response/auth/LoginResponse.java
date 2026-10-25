package vn.unipass.dto.response.auth;

import com.fasterxml.jackson.annotation.JsonInclude;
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

    Boolean otpRequired;
    CurrentUserResponse user;
}
