package vn.unipass.dto.response.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AuthResponse {

    @Schema(description = "Bearer token for protected endpoints. Send it as `Authorization: Bearer <token>`.")
    String accessToken;
    @Schema(description = "Token used to obtain a new access token.")
    String refreshToken;
    @Schema(description = "Profile of the logged-in account.")
    UserResponse user;
}
