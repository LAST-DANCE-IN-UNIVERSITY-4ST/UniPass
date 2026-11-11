package vn.unipass.service.impl;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.notification.ApprovalRequirement;
import vn.unipass.domain.notification.ApproverCandidate;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.repository.ApprovalPolicyRepository;
import vn.unipass.repository.NotificationRecipientRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.service.NotificationRecipientResolver;
import vn.unipass.service.calculator.ApproverEligibility;
import vn.unipass.service.calculator.SettlementApprovalCalculator;

/**
 * Settlement approvers by the approval policy, not by a guess: the role and organization type of the policy lines of the
 * step, minus the maker and anyone who already decided this version. Source: docs/database/08-revenue-clearing.md §4.11, §4.12;
 * .vibe/UNI-81/SPECS.md B15, Q7.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class NotificationRecipientResolverImpl implements NotificationRecipientResolver {

    private static final String POLICY_CODE = "SETTLEMENT_DUAL_CONTROL";
    private static final String OPERATOR_ACCOUNTANT_ROLE = "OPERATOR_ACCOUNTANT";

    ApprovalPolicyRepository approvalPolicyRepository;
    SettlementApprovalRepository settlementApprovalRepository;
    NotificationRecipientRepository recipientRepository;
    Clock clock;

    // Lists the accounts that may approve the given step now; an empty list means no one can be named, so no one is told. Source: UNI-81 B15, Q7.
    @Override
    @Transactional(readOnly = true)
    public List<UUID> settlementApprovers(SettlementRun run, short step) {
        log.info("[NotificationRecipientResolver.settlementApprovers] run={}, step={}", run.getRunNo(), step);
        List<ApprovalPolicy> allPolicies = approvalPolicyRepository.findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc(POLICY_CODE);
        List<ApprovalPolicy> applicable = SettlementApprovalCalculator.applicablePolicies(allPolicies, run.getTotalSubsidyVnd());
        List<ApprovalPolicy> stepPolicies = SettlementApprovalCalculator.policiesForStep(applicable, step);
        if (stepPolicies.isEmpty()) {
            log.warn("[NotificationRecipientResolver.settlementApprovers] run {} has no policy line for step {}", run.getRunNo(), step);
            return List.of();
        }
        List<ApprovalRequirement> requirements = stepPolicies.stream()
                .map(policy -> new ApprovalRequirement(policy.getRequiredRoleCode(), policy.getRequiredOrganizationType()))
                .toList();
        Set<String> roleCodes = requirements.stream().map(ApprovalRequirement::roleCode).collect(Collectors.toSet());
        List<ApproverCandidate> candidates = recipientRepository.findCandidates(roleCodes);
        Set<UUID> decided = settlementApprovalRepository
                .findBySettlementRunIdAndRunVersionOrderByStepNoAscDecidedAtAsc(run.getSettlementRunId(), run.getRunVersion()).stream()
                .map(SettlementApproval::getDecidedBy)
                .collect(Collectors.toSet());
        List<UUID> approvers = ApproverEligibility.select(candidates, requirements, run.getCalculatedBy(), decided, clock.instant());
        log.info("[NotificationRecipientResolver.settlementApprovers] run={}, step={}, approvers={}", run.getRunNo(), step, approvers.size());
        return approvers;
    }

    // Lists the active staff holding the permission through a grant in force; no one holding it means no one is told. Source: UNI-81 B15, Q7.
    @Override
    @Transactional(readOnly = true)
    public List<UUID> permissionHolders(String permissionCode) {
        List<UUID> holders = ApproverEligibility.selectEffective(
                recipientRepository.findPermissionHolders(permissionCode, UserAccountStatus.ACTIVE), clock.instant());
        log.info("[NotificationRecipientResolver.permissionHolders] permission={}, holders={}", permissionCode, holders.size());
        return holders;
    }

    // Lists the active staff of the organization holding the permission through a grant in force. Source: UNI-81 B15.
    @Override
    @Transactional(readOnly = true)
    public List<UUID> permissionHoldersInOrganization(String permissionCode, Integer organizationId) {
        List<UUID> holders = ApproverEligibility.selectEffective(
                recipientRepository.findPermissionHoldersInOrganization(permissionCode, organizationId, UserAccountStatus.ACTIVE), clock.instant());
        log.info("[NotificationRecipientResolver.permissionHoldersInOrganization] permission={}, organization={}, holders={}",
                permissionCode, organizationId, holders.size());
        return holders;
    }

    // Lists the operator accountants of the given organizations; an organization with none is left out, so no one is told for it. Source: srs-08 UP-CLR-13.
    @Override
    @Transactional(readOnly = true)
    public List<UUID> statementAccountants(Collection<Integer> organizationIds) {
        log.info("[NotificationRecipientResolver.statementAccountants] organizations={}", organizationIds.size());
        if (organizationIds.isEmpty()) {
            return List.of();
        }
        List<ApproverCandidate> candidates = recipientRepository.findCandidatesInOrganizations(OPERATOR_ACCOUNTANT_ROLE, organizationIds);
        return ApproverEligibility.selectAll(candidates, List.of(new ApprovalRequirement(OPERATOR_ACCOUNTANT_ROLE, null)), clock.instant());
    }
}
