package vn.unipass.dto.response.auth;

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

    UUID userAccountId;
    String loginIdentifier;
    UserType userType;
    UserAccountStatus status;
    OffsetDateTime lastLoginAt;
    OffsetDateTime createdAt;
}
