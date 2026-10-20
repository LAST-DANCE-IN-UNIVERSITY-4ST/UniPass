package vn.unipass.clearing.api;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * The signed-in user as other modules see it: account, kind, effective roles, and the staff organization.
 * Source: docs/specs/architecture/03-giao-dien-module.md §2 (AuthZ), docs/database/01-iam-rbac.md §6.
 */
public record AuthenticatedUser(UUID accountId, String userType, List<String> roleCodes, OptionalInt organizationId) {

    /** Requires every field and freezes the role list. Source: 03-giao-dien-module.md §2. */
    public AuthenticatedUser {
        Objects.requireNonNull(accountId, "accountId");
        Objects.requireNonNull(userType, "userType");
        roleCodes = List.copyOf(roleCodes);
        Objects.requireNonNull(organizationId, "organizationId");
    }
}
