package vn.unipass.service.calculator;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.enums.ApprovalAppliesWhen;
import vn.unipass.enums.ApprovalDecision;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Pure calculator for settlement run approvals: determines which policies apply, matches approver credentials,
 * and checks whether an approval step is fully completed.
 * Pure logic without Spring dependency or I/O.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-06, 27, 28; docs/database/08-revenue-clearing.md §4.11, §4.12.
 */
public final class SettlementApprovalCalculator {

    private SettlementApprovalCalculator() {
    }

    /**
     * Filters approval policies that apply to a settlement run given its total subsidy.
     * AppliesWhen = ALWAYS always applies. AppliesWhen = HAS_SUBSIDY applies only when totalSubsidyVnd > 0.
     * Source: srs-08 UP-CLR-06, UP-CLR-28, Q93, Q100a; 08 §4.11.
     */
    public static List<ApprovalPolicy> applicablePolicies(List<ApprovalPolicy> allPolicies, long totalSubsidyVnd) {
        if (allPolicies == null) {
            return List.of();
        }
        return allPolicies.stream()
                .filter(policy -> {
                    if (policy.getAppliesWhen() == ApprovalAppliesWhen.ALWAYS) {
                        return true;
                    }
                    if (policy.getAppliesWhen() == ApprovalAppliesWhen.HAS_SUBSIDY) {
                        return totalSubsidyVnd > 0;
                    }
                    return false;
                })
                .toList();
    }

    /**
     * Filters policies belonging to a specific approval level/step (1 or 2).
     */
    public static List<ApprovalPolicy> policiesForStep(List<ApprovalPolicy> applicablePolicies, short stepNo) {
        if (applicablePolicies == null) {
            return List.of();
        }
        return applicablePolicies.stream()
                .filter(policy -> policy.getStepNo() != null && policy.getStepNo() == stepNo)
                .toList();
    }

    /**
     * Determines the required approval step number for a settlement run awaiting approval.
     * PENDING_APPROVAL -> 1; LEVEL_1_APPROVED -> 2.
     * Other statuses throw SETTLEMENT_RUN_NOT_AWAITING_APPROVAL.
     */
    public static short requiredStepForStatus(SettlementRunStatus status) {
        if (status == SettlementRunStatus.PENDING_APPROVAL) {
            return 1;
        }
        if (status == SettlementRunStatus.LEVEL_1_APPROVED) {
            return 2;
        }
        throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL);
    }

    /**
     * Matches the caller's active roles and organization type against the policies of the current step.
     * Source: srs-01 UP-IAM-10; srs-08 UP-CLR-28.
     */
    public static Optional<ApprovalPolicy> matchPolicy(List<ApprovalPolicy> stepPolicies,
                                                       Set<String> callerRoleCodes,
                                                       String callerOrgType) {
        if (stepPolicies == null || callerRoleCodes == null || callerOrgType == null) {
            return Optional.empty();
        }
        return stepPolicies.stream()
                .filter(policy -> callerRoleCodes.contains(policy.getRequiredRoleCode())
                        && (policy.getRequiredOrganizationType() == null
                        || policy.getRequiredOrganizationType().equals(callerOrgType)))
                .findFirst();
    }

    /**
     * Checks whether every mandatory policy of a step has at least one APPROVED decision in the given run version.
     * When totalSubsidyVnd > 0, step 2 requires both REGULATOR and FINANCE authorities to approve.
     * Source: srs-08 UP-CLR-06, UP-CLR-27, UP-CLR-28.
     */
    public static boolean isStepFullyApproved(short stepNo,
                                             List<ApprovalPolicy> applicablePolicies,
                                             List<SettlementApproval> currentVersionApprovals) {
        List<ApprovalPolicy> stepPolicies = policiesForStep(applicablePolicies, stepNo);
        if (stepPolicies.isEmpty()) {
            return false;
        }
        if (currentVersionApprovals == null || currentVersionApprovals.isEmpty()) {
            return false;
        }
        for (ApprovalPolicy policy : stepPolicies) {
            boolean approved = currentVersionApprovals.stream()
                    .anyMatch(approval -> approval.getApprovalPolicyId().equals(policy.getApprovalPolicyId())
                            && approval.getDecision() == ApprovalDecision.APPROVED);
            if (!approved) {
                return false;
            }
        }
        return true;
    }
}

