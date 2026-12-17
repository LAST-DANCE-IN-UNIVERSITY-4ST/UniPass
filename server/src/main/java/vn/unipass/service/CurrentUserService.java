package vn.unipass.service;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.security.AuthenticatedUser;

/**
 * The AuthZ interface other modules call: who is logged in, which permissions they hold now, which organization.
 * Source: srs-01 UP-IAM-04, UP-IAM-05, UP-IAM-09; docs/specs/architecture/03-giao-dien-module.md (AuthZ).
 */
public interface CurrentUserService {

    Optional<AuthenticatedUser> currentUser();

    UUID currentUserId();

    Integer currentOrganizationId();

    boolean hasPermission(String permissionCode);

    Optional<EffectiveAccess> loadEffectiveAccess(UUID userAccountId);

    /** Account state and the roles and permissions that count at the moment of the call (UP-IAM-09). */
    record EffectiveAccess(
            UserAccountStatus status,
            boolean mustChangePassword,
            Set<String> roleCodes,
            Set<String> permissionCodes) {}
}
