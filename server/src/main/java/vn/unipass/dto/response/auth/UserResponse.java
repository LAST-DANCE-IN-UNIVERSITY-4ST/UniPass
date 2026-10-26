package vn.unipass.dto.response.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserResponse {

    @Schema(description = "Account identifier.", example = "0b6f6c9e-3f7a-4c52-9a43-5d2f8c1e7a10")
    UUID userAccountId;
    @Schema(description = "Login identifier of the account.", example = "passenger01")
    String loginIdentifier;
    @Schema(description = "Kind of account, for example PASSENGER.")
    UserType userType;
    @Schema(description = "Account status. A locked or disabled account cannot log in.")
    UserAccountStatus status;
    @Schema(description = "Time of the last successful login. Empty before the first login.")
    OffsetDateTime lastLoginAt;
    @Schema(description = "Time the account was created.")
    OffsetDateTime createdAt;
}
