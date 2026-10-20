package vn.unipass.clearing.domain.service;

import java.util.Collection;
import java.util.Map;
import vn.unipass.clearing.domain.error.RoleAssignmentRejected;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleScopeType;

/** Rules a new role grant must pass before it is written. Source: srs-01 UP-IAM-05, UP-IAM-08, docs/database/01-iam-rbac.md §4.9, §4.10. */
public final class RoleAssignmentGuard {

    private static final Map<String, String> CONFLICTS = Map.of(
            "CLEARING_OPERATOR", "CLEARING_APPROVER",
            "CLEARING_APPROVER", "CLEARING_OPERATOR");

    private RoleAssignmentGuard() {
    }

    /**
     * Rejects an ORGANIZATION role whose organization is not the staff member's own, and a maker/checker pair on one person.
     * Source: UP-IAM-05 (Q34), UP-IAM-08, 01 §4.9 (organization role needs OrganizationId).
     */
    public static void check(int staffOrganizationId, Collection<String> heldRoleCodes, RoleDefinition newRole,
            Integer newOrganizationId) {
        if (newRole.scopeType() == RoleScopeType.ORGANIZATION) {
            if (newOrganizationId == null) {
                throw new RoleAssignmentRejected(newRole.code() + " cần tổ chức");
            }
            if (newOrganizationId != staffOrganizationId) {
                throw new RoleAssignmentRejected(newRole.code() + " phải thuộc tổ chức của nhân viên");
            }
        }
        String conflicting = CONFLICTS.get(newRole.code());
        if (conflicting != null && heldRoleCodes.contains(conflicting)) {
            throw new RoleAssignmentRejected(newRole.code() + " không được gán cho người đang giữ " + conflicting);
        }
    }
}
