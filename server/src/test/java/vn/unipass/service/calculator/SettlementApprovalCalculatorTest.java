package vn.unipass.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.enums.ApprovalAppliesWhen;
import vn.unipass.enums.ApprovalDecision;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Pure unit tests for SettlementApprovalCalculator (TEST.md U1–U17).
 * Pure domain logic: no Spring Boot, no database, no I/O.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, 27, 28; docs/database/08-revenue-clearing.md §4.11, §4.12.
 */
class SettlementApprovalCalculatorTest {

    private ApprovalPolicy policyFmc;
    private ApprovalPolicy policySxd;
    private ApprovalPolicy policyStc;
    private List<ApprovalPolicy> allPolicies;

    @BeforeEach
    void setUp() {
        policyFmc = ApprovalPolicy.builder()
                .approvalPolicyId((short) 1)
                .policyCode("AP_FMC_STEP1")
                .stepNo((short) 1)
                .requiredRoleCode("CLEARING_APPROVER")
                .requiredOrganizationType("CLEARING_CENTER")
                .isMandatory(true)
                .appliesWhen(ApprovalAppliesWhen.ALWAYS)
                .build();

        policySxd = ApprovalPolicy.builder()
                .approvalPolicyId((short) 2)
                .policyCode("AP_SGTVT_STEP2")
                .stepNo((short) 2)
                .requiredRoleCode("REGULATOR_APPROVER")
                .requiredOrganizationType("REGULATOR")
                .isMandatory(true)
                .appliesWhen(ApprovalAppliesWhen.ALWAYS)
                .build();

        policyStc = ApprovalPolicy.builder()
                .approvalPolicyId((short) 3)
                .policyCode("AP_STC_STEP2_SUBSIDY")
                .stepNo((short) 2)
                .requiredRoleCode("FINANCE_APPROVER")
                .requiredOrganizationType("FINANCE_AUTHORITY")
                .isMandatory(true)
                .appliesWhen(ApprovalAppliesWhen.HAS_SUBSIDY)
                .build();

        allPolicies = List.of(policyFmc, policySxd, policyStc);
    }

    private SettlementApproval buildApproval(short policyId, short stepNo, ApprovalDecision decision) {
        return SettlementApproval.builder()
                .settlementApprovalId(1L)
                .settlementRunId(UUID.randomUUID())
                .approvalPolicyId(policyId)
                .stepNo(stepNo)
                .runVersion((short) 1)
                .decision(decision)
                .decidedBy(UUID.randomUUID())
                .decidedAt(OffsetDateTime.now())
                .build();
    }

    @Test
    @DisplayName("U1: applicablePolicies with 0 subsidy returns 2 policies without STC")
    void u1_applicablePolicies_withoutSubsidy() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 0L);
        assertThat(applicable).containsExactly(policyFmc, policySxd);
    }

    @Test
    @DisplayName("U2: applicablePolicies with 100,000 VND subsidy returns all 3 policies including STC")
    void u2_applicablePolicies_withSubsidy() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 100_000L);
        assertThat(applicable).containsExactly(policyFmc, policySxd, policyStc);
    }

    @Test
    @DisplayName("U3: isStepFullyApproved(2) with subsidy and only SGTVT approved returns false (mandatory test)")
    void u3_step2WithSubsidy_onlySxdApproved_returnsFalse() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 100_000L);
        List<SettlementApproval> approvals = List.of(
                buildApproval((short) 2, (short) 2, ApprovalDecision.APPROVED)
        );

        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 2, applicable, approvals);
        assertThat(fullyApproved).isFalse();
    }

    @Test
    @DisplayName("U4: isStepFullyApproved(2) with subsidy and both SGTVT, STC approved (SGTVT then STC) returns true")
    void u4_step2WithSubsidy_sxdThenStcApproved_returnsTrue() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 100_000L);
        List<SettlementApproval> approvals = List.of(
                buildApproval((short) 2, (short) 2, ApprovalDecision.APPROVED),
                buildApproval((short) 3, (short) 2, ApprovalDecision.APPROVED)
        );

        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 2, applicable, approvals);
        assertThat(fullyApproved).isTrue();
    }

    @Test
    @DisplayName("U5: isStepFullyApproved(2) with subsidy and both STC, SGTVT approved (STC then SGTVT) returns true")
    void u5_step2WithSubsidy_stcThenSxdApproved_returnsTrue() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 100_000L);
        List<SettlementApproval> approvals = List.of(
                buildApproval((short) 3, (short) 2, ApprovalDecision.APPROVED),
                buildApproval((short) 2, (short) 2, ApprovalDecision.APPROVED)
        );

        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 2, applicable, approvals);
        assertThat(fullyApproved).isTrue();
    }

    @Test
    @DisplayName("U6: isStepFullyApproved(2) without subsidy and SGTVT approved returns true")
    void u6_step2WithoutSubsidy_sxdApproved_returnsTrue() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 0L);
        List<SettlementApproval> approvals = List.of(
                buildApproval((short) 2, (short) 2, ApprovalDecision.APPROVED)
        );

        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 2, applicable, approvals);
        assertThat(fullyApproved).isTrue();
    }

    @Test
    @DisplayName("U7: isStepFullyApproved(1) when FMC approved returns true")
    void u7_step1_fmcApproved_returnsTrue() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 0L);
        List<SettlementApproval> approvals = List.of(
                buildApproval((short) 1, (short) 1, ApprovalDecision.APPROVED)
        );

        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 1, applicable, approvals);
        assertThat(fullyApproved).isTrue();
    }

    @Test
    @DisplayName("U8: isStepFullyApproved(1) when no one approved returns false")
    void u8_step1_noApprovals_returnsFalse() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 0L);
        boolean fullyApproved = SettlementApprovalCalculator.isStepFullyApproved((short) 1, applicable, List.of());
        assertThat(fullyApproved).isFalse();
    }

    @Test
    @DisplayName("U9: matchPolicy step 1 with CLEARING_APPROVER and CLEARING_CENTER matches policy 1")
    void u9_matchPolicy_step1_fmcApprover_matches() {
        List<ApprovalPolicy> step1 = SettlementApprovalCalculator.policiesForStep(allPolicies, (short) 1);
        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step1, Set.of("CLEARING_APPROVER"), "CLEARING_CENTER");

        assertThat(match).isPresent();
        assertThat(match.get().getPolicyCode()).isEqualTo("AP_FMC_STEP1");
    }

    @Test
    @DisplayName("U10: matchPolicy step 1 with REGULATOR_APPROVER returns empty")
    void u10_matchPolicy_step1_regulatorApprover_returnsEmpty() {
        List<ApprovalPolicy> step1 = SettlementApprovalCalculator.policiesForStep(allPolicies, (short) 1);
        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step1, Set.of("REGULATOR_APPROVER"), "REGULATOR");

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("U11: matchPolicy step 2 without subsidy with FINANCE_APPROVER returns empty")
    void u11_matchPolicy_step2WithoutSubsidy_financeApprover_returnsEmpty() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 0L);
        List<ApprovalPolicy> step2 = SettlementApprovalCalculator.policiesForStep(applicable, (short) 2);

        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step2, Set.of("FINANCE_APPROVER"), "FINANCE_AUTHORITY");

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("U12: matchPolicy step 2 with subsidy with FINANCE_APPROVER matches policy 3 (STC)")
    void u12_matchPolicy_step2WithSubsidy_financeApprover_matches() {
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, 50_000L);
        List<ApprovalPolicy> step2 = SettlementApprovalCalculator.policiesForStep(applicable, (short) 2);

        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step2, Set.of("FINANCE_APPROVER"), "FINANCE_AUTHORITY");

        assertThat(match).isPresent();
        assertThat(match.get().getPolicyCode()).isEqualTo("AP_STC_STEP2_SUBSIDY");
    }

    @Test
    @DisplayName("U13: matchPolicy with CLEARING_APPROVER but wrong organization type returns empty")
    void u13_matchPolicy_wrongOrgType_returnsEmpty() {
        List<ApprovalPolicy> step1 = SettlementApprovalCalculator.policiesForStep(allPolicies, (short) 1);
        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step1, Set.of("CLEARING_APPROVER"), "REGULATOR");

        assertThat(match).isEmpty();
    }

    @Test
    @DisplayName("U14: matchPolicy with multiple roles including CLEARING_APPROVER matches policy 1")
    void u14_matchPolicy_multipleRoles_matches() {
        List<ApprovalPolicy> step1 = SettlementApprovalCalculator.policiesForStep(allPolicies, (short) 1);
        Optional<ApprovalPolicy> match = SettlementApprovalCalculator.matchPolicy(
                step1, Set.of("SUPPORT_AGENT", "CLEARING_APPROVER"), "CLEARING_CENTER");

        assertThat(match).isPresent();
        assertThat(match.get().getPolicyCode()).isEqualTo("AP_FMC_STEP1");
    }

    @Test
    @DisplayName("U15: requiredStepForStatus(PENDING_APPROVAL) returns 1")
    void u15_requiredStepForStatus_pendingApproval() {
        short step = SettlementApprovalCalculator.requiredStepForStatus(SettlementRunStatus.PENDING_APPROVAL);
        assertThat(step).isEqualTo((short) 1);
    }

    @Test
    @DisplayName("U16: requiredStepForStatus(LEVEL_1_APPROVED) returns 2")
    void u16_requiredStepForStatus_level1Approved() {
        short step = SettlementApprovalCalculator.requiredStepForStatus(SettlementRunStatus.LEVEL_1_APPROVED);
        assertThat(step).isEqualTo((short) 2);
    }

    @Test
    @DisplayName("U17: requiredStepForStatus for non-awaiting statuses throws SETTLEMENT_RUN_NOT_AWAITING_APPROVAL")
    void u17_requiredStepForStatus_nonAwaiting_throwsException() {
        assertThatThrownBy(() -> SettlementApprovalCalculator.requiredStepForStatus(SettlementRunStatus.CALCULATED))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL));

        assertThatThrownBy(() -> SettlementApprovalCalculator.requiredStepForStatus(SettlementRunStatus.APPROVED))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL));

        assertThatThrownBy(() -> SettlementApprovalCalculator.requiredStepForStatus(SettlementRunStatus.REJECTED))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL));
    }
}

