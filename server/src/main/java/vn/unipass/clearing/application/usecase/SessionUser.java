package vn.unipass.clearing.application.usecase;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;
import vn.unipass.clearing.api.AuthenticatedUser;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.UserType;

/** The signed-in user of one request with the grants effective at that moment. Source: docs/database/01-iam-rbac.md §6, srs-01 UP-IAM-09. */
public record SessionUser(UUID accountId, UserType userType, List<RoleGrant> effectiveGrants,
        OptionalInt staffOrganizationId) {

    /** Requires every field and freezes the grant list. Source: 01 §6. */
    public SessionUser {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(userType, "userType");
        effectiveGrants = List.copyOf(effectiveGrants);
        Objects.requireNonNull(staffOrganizationId, "staffOrganizationId");
    }

    /** Codes of the effective roles. Source: 01 §6 step 1. */
    public List<String> roleCodes() {
        return effectiveGrants.stream().map(g -> g.role().code()).distinct().sorted().toList();
    }

    /** Tells whether an effective role grants the permission. Source: UP-IAM-04. */
    public boolean hasPermission(String permissionCode) {
        return effectiveGrants.stream().anyMatch(g -> g.role().permissionCodes().contains(permissionCode));
    }

    /** Organization filter for the permission: none when a granting role sees ALL, else the staff organization. Source: UP-IAM-05, Q34. */
    public OptionalInt organizationScope(String permissionCode) {
        List<RoleGrant> granting = effectiveGrants.stream()
                .filter(g -> g.role().permissionCodes().contains(permissionCode))
                .toList();
        boolean seesAll = granting.stream().anyMatch(g -> g.role().dataScope() == DataScope.ALL);
        boolean ownOrganization = granting.stream().anyMatch(g -> g.role().dataScope() == DataScope.OWN_ORGANIZATION);
        if (!seesAll && ownOrganization) {
            return staffOrganizationId;
        }
        return OptionalInt.empty();
    }

    /** View of this user for other modules. Source: docs/specs/architecture/03-giao-dien-module.md §2. */
    public AuthenticatedUser toAuthenticatedUser() {
        return new AuthenticatedUser(accountId, userType.name(), roleCodes(), staffOrganizationId);
    }
}
