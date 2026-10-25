package vn.unipass.dto.response.auth;

import java.util.Set;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.UserType;

/** The logged-in user with the roles and permissions valid now (srs-01 UP-IAM-04, UP-IAM-09, UP-IAM-23). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CurrentUserResponse {

    UUID userAccountId;
    UserType userType;
    String email;
    String fullName;
    Integer organizationId;
    Set<String> roles;
    Set<String> permissions;
    Boolean mustChangePassword;
}
