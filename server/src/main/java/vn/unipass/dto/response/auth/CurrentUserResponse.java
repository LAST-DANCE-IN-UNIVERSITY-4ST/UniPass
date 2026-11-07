package vn.unipass.dto.response.auth;

import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "Account identifier.", example = "0b6f6c9e-3f7a-4c52-9a43-5d2f8c1e7a10")
    UUID userAccountId;
    @Schema(description = "Kind of account: STAFF or PASSENGER.")
    UserType userType;
    @Schema(description = "Login email of the account.", example = "passenger@unipass.local")
    String email;
    @Schema(description = "Full name from the staff or passenger record. Empty when none is stored.")
    String fullName;
    @Schema(description = "Organization of a staff member. Empty for a passenger.")
    Integer organizationId;
    @Schema(description = "Organization code of a staff member (e.g. TRANSERCO, METRO). Empty for a passenger.")
    String organizationCode;
    @Schema(description = "Organization type of a staff member (e.g. BUS_OPERATOR, METRO_OPERATOR). Empty for a passenger.")
    String organizationType;
    @Schema(description = "Role codes granted and valid now (srs-01 UP-IAM-04).", example = "[\"PASSENGER\"]")
    Set<String> roles;
    @Schema(description = "Permission codes of those roles (srs-01 UP-IAM-09).")
    Set<String> permissions;
    @Schema(description = "True when the account must change its password before any other call (srs-01 UP-IAM-23).")
    Boolean mustChangePassword;
}
