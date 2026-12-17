package vn.unipass.mapper;

import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.unipass.dto.response.auth.CurrentUserResponse;
import vn.unipass.entity.UserAccount;

@Mapper(componentModel = "spring")
public interface UserMapper {

    // Account plus profile name, organization and effective access (srs-01 UP-IAM-04, UP-IAM-09).
    @Mapping(target = "userAccountId", source = "account.userAccountId")
    @Mapping(target = "userType", source = "account.userType")
    @Mapping(target = "email", source = "account.loginIdentifier")
    @Mapping(target = "mustChangePassword", source = "account.mustChangePassword")
    @Mapping(target = "fullName", source = "fullName")
    @Mapping(target = "organizationId", source = "organizationId")
    @Mapping(target = "organizationCode", source = "organizationCode")
    @Mapping(target = "organizationType", source = "organizationType")
    @Mapping(target = "roles", source = "roles")
    @Mapping(target = "permissions", source = "permissions")
    CurrentUserResponse toCurrentUserResponse(UserAccount account, String fullName, Integer organizationId,
            String organizationCode, String organizationType, Set<String> roles, Set<String> permissions);
}
