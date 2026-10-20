package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.clearing.domain.error.RoleAssignmentRejected;
import vn.unipass.clearing.domain.model.DataScope;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleScopeType;
import vn.unipass.clearing.domain.service.RoleAssignmentGuard;

/** Unit behaviors U14–U15 of .vibe/UNI-13/TEST.md. */
class RoleAssignmentGuardTest {

    private static final int ORG_A = 4;
    private static final int ORG_B = 5;
    private static final RoleDefinition ACCOUNTANT = role("OPERATOR_ACCOUNTANT", RoleScopeType.ORGANIZATION);
    private static final RoleDefinition AUDITOR = role("AUDITOR", RoleScopeType.GLOBAL);
    private static final RoleDefinition OPERATOR = role("CLEARING_OPERATOR", RoleScopeType.GLOBAL);
    private static final RoleDefinition APPROVER = role("CLEARING_APPROVER", RoleScopeType.GLOBAL);

    @Test
    @DisplayName("U14 organization role of another organization is refused")
    void u14_otherOrganizationIsRefused() {
        assertThatThrownBy(() -> RoleAssignmentGuard.check(ORG_A, List.of(), ACCOUNTANT, ORG_B))
                .isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-05
    }

    @Test
    @DisplayName("U14 organization role of the staff's own organization is accepted")
    void u14_ownOrganizationIsAccepted() {
        assertThatCode(() -> RoleAssignmentGuard.check(ORG_A, List.of(), ACCOUNTANT, ORG_A)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U14 organization role without an organization is refused")
    void u14_organizationRoleNeedsOrganization() {
        assertThatThrownBy(() -> RoleAssignmentGuard.check(ORG_A, List.of(), ACCOUNTANT, null))
                .isInstanceOf(RoleAssignmentRejected.class); // 01 §4.9
    }

    @Test
    @DisplayName("U14 global role without an organization is accepted")
    void u14_globalRoleWithoutOrganizationIsAccepted() {
        assertThatCode(() -> RoleAssignmentGuard.check(ORG_A, List.of(), AUDITOR, null)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("U15 CLEARING_APPROVER on a CLEARING_OPERATOR holder is refused")
    void u15_approverOnOperatorIsRefused() {
        assertThatThrownBy(() -> RoleAssignmentGuard.check(ORG_A, List.of("CLEARING_OPERATOR"), APPROVER, null))
                .isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-08
    }

    @Test
    @DisplayName("U15 CLEARING_OPERATOR on a CLEARING_APPROVER holder is refused")
    void u15_operatorOnApproverIsRefused() {
        assertThatThrownBy(() -> RoleAssignmentGuard.check(ORG_A, List.of("CLEARING_APPROVER"), OPERATOR, null))
                .isInstanceOf(RoleAssignmentRejected.class); // UP-IAM-08
    }

    @Test
    @DisplayName("U15 CLEARING_APPROVER on an AUDITOR holder is accepted")
    void u15_approverOnAuditorIsAccepted() {
        assertThatCode(() -> RoleAssignmentGuard.check(ORG_A, List.of("AUDITOR"), APPROVER, null))
                .doesNotThrowAnyException();
    }

    private static RoleDefinition role(String code, RoleScopeType scope) {
        DataScope dataScope = scope == RoleScopeType.ORGANIZATION ? DataScope.OWN_ORGANIZATION : DataScope.ALL;
        return new RoleDefinition((short) 1, code, scope, dataScope, Set.of());
    }
}
