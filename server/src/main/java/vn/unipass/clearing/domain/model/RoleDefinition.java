package vn.unipass.clearing.domain.model;

import java.util.Objects;
import java.util.Set;

/** A seeded role with its scope rules and permission codes. Source: docs/database/01-iam-rbac.md §4.6, §7. */
public record RoleDefinition(short id, String code, RoleScopeType scopeType, DataScope dataScope,
        Set<String> permissionCodes) {

    /** Requires the code and scope fields and freezes the permission set. Source: 01 §4.6. */
    public RoleDefinition {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(scopeType, "scopeType");
        Objects.requireNonNull(dataScope, "dataScope");
        permissionCodes = Set.copyOf(permissionCodes);
    }
}
