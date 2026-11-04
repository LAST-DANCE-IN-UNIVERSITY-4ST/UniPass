package vn.unipass.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.config.ClearingProperties;
import vn.unipass.domain.auth.RoleGrantValidity;
import vn.unipass.dto.response.clearing.SettlementTaskResponse;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.Staff;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementTaskType;
import vn.unipass.repository.ApprovalPolicyRepository;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.SettlementTaskService;
import vn.unipass.service.calculator.SettlementApprovalCalculator;
import vn.unipass.service.calculator.StatementDeadlineCalculator;

/**
 * Builds the caller's task list from the permissions they hold: an operator's accountant sees statements to answer, the
 * maker sees runs to calculate, recalculate or submit, an approver sees runs waiting at their level.
 * Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §8; .vibe/UNI-73/SPECS.md B19, Q9 (A).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementTaskServiceImpl implements SettlementTaskService {

    private static final String POLICY_CODE = "SETTLEMENT_DUAL_CONTROL";

    SettlementRunRepository settlementRunRepository;
    OperatorStatementRepository operatorStatementRepository;
    ApprovalPolicyRepository approvalPolicyRepository;
    SettlementApprovalRepository settlementApprovalRepository;
    StaffRepository staffRepository;
    OrganizationRepository organizationRepository;
    UserRoleRepository userRoleRepository;
    CurrentUserService currentUserService;
    ClearingProperties clearingProperties;
    Clock clock;

    // The caller's pending work, one list for the permissions they hold (QT §8; UNI-73 B19).
    @Override
    @Transactional(readOnly = true)
    public List<SettlementTaskResponse> listTasks() {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementTaskService.listTasks] Listing tasks of user {}", caller);
        List<SettlementTaskResponse> tasks = new ArrayList<>();
        if (currentUserService.hasPermission("STATEMENT:CONFIRM")) {
            tasks.addAll(statementsToAnswer());
        }
        if (currentUserService.hasPermission("SETTLEMENT:RUN")) {
            tasks.addAll(makerTasks(caller));
        }
        if (currentUserService.hasPermission("SETTLEMENT:APPROVE")) {
            tasks.addAll(approverTasks(caller));
        }
        log.info("[SettlementTaskService.listTasks] {} tasks for user {}", tasks.size(), caller);
        return tasks;
    }

    // DRAFT statements of the caller's organization in the current version of a CALCULATED run, with the deadline.
    private List<SettlementTaskResponse> statementsToAnswer() {
        Integer organizationId = currentUserService.currentOrganizationId();
        if (organizationId == null) {
            return List.of();
        }
        List<OperatorStatement> statements = operatorStatementRepository.findCurrent(
                SettlementRunStatus.CALCULATED, OperatorStatementStatus.DRAFT, organizationId);
        Map<UUID, SettlementRun> runs = runsOf(statements);
        return statements.stream().map(statement -> {
            SettlementRun run = runs.get(statement.getSettlementRunId());
            return base(run, SettlementTaskType.CONFIRM_STATEMENT)
                    .operatorStatementId(statement.getOperatorStatementId())
                    .statementNo(statement.getStatementNo())
                    .confirmDeadlineAt(StatementDeadlineCalculator.deadlineOfStatement(run.getCalculatedAt(),
                            run.getRunVersion(), statement.getRunVersion(), clearingProperties.autoConfirmDays()))
                    .build();
        }).toList();
    }

    // Runs the caller made: calculate a DRAFT, recalculate a REJECTED or disputed run, submit a run that is fully answered.
    private List<SettlementTaskResponse> makerTasks(UUID caller) {
        List<SettlementTaskResponse> tasks = new ArrayList<>();
        List<SettlementRun> runs = settlementRunRepository.findByStatusInOrderByPeriodStartDesc(
                List.of(SettlementRunStatus.DRAFT, SettlementRunStatus.CALCULATED, SettlementRunStatus.REJECTED));
        for (SettlementRun run : runs) {
            if (!run.getCalculatedBy().equals(caller)) {
                continue;
            }
            if (run.getStatus() == SettlementRunStatus.DRAFT) {
                tasks.add(base(run, SettlementTaskType.CALCULATE).build());
            } else if (run.getStatus() == SettlementRunStatus.REJECTED) {
                tasks.add(base(run, SettlementTaskType.RECALCULATE).build());
            } else {
                List<OperatorStatement> statements = operatorStatementRepository
                        .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
                if (statements.stream().anyMatch(s -> s.getStatus() == OperatorStatementStatus.DISPUTED)) {
                    tasks.add(base(run, SettlementTaskType.RECALCULATE).build());
                } else if (!statements.isEmpty() && statements.stream().allMatch(
                        s -> s.getStatus() == OperatorStatementStatus.CONFIRMED
                                || s.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED)) {
                    tasks.add(base(run, SettlementTaskType.SUBMIT)
                            .autoConfirmedStatementNos(autoConfirmedNos(statements)).build());
                }
            }
        }
        return tasks;
    }

    // Runs waiting at the caller's level: not their own run, not decided by them in this version, and their role and
    // organization type match a policy row of the step (UP-CLR-15, UP-CLR-28).
    private List<SettlementTaskResponse> approverTasks(UUID caller) {
        Staff staff = staffRepository.findById(caller).orElse(null);
        if (staff == null) {
            return List.of();
        }
        Organization organization = organizationRepository.findById(staff.getOrganizationId()).orElse(null);
        if (organization == null) {
            return List.of();
        }
        Instant now = clock.instant();
        Set<String> roleCodes = userRoleRepository.findWithRoleAndPermissions(caller).stream()
                .filter(ur -> RoleGrantValidity.isEffective(ur.getValidFrom().toInstant(),
                        ur.getValidTo() != null ? ur.getValidTo().toInstant() : null, now))
                .map(ur -> ur.getRole().getRoleCode())
                .collect(Collectors.toSet());
        List<ApprovalPolicy> allPolicies = approvalPolicyRepository.findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc(POLICY_CODE);

        List<SettlementTaskResponse> tasks = new ArrayList<>();
        List<SettlementRun> runs = settlementRunRepository.findByStatusInOrderByPeriodStartDesc(
                List.of(SettlementRunStatus.PENDING_APPROVAL, SettlementRunStatus.LEVEL_1_APPROVED));
        for (SettlementRun run : runs) {
            if (run.getCalculatedBy().equals(caller)
                    || settlementApprovalRepository.existsBySettlementRunIdAndRunVersionAndDecidedBy(
                            run.getSettlementRunId(), run.getRunVersion(), caller)) {
                continue;
            }
            short step = SettlementApprovalCalculator.requiredStepForStatus(run.getStatus());
            List<ApprovalPolicy> stepPolicies = SettlementApprovalCalculator.policiesForStep(
                    SettlementApprovalCalculator.applicablePolicies(allPolicies, run.getTotalSubsidyVnd()), step);
            if (SettlementApprovalCalculator.matchPolicy(stepPolicies, roleCodes, organization.getOrganizationType()).isEmpty()) {
                continue;
            }
            List<OperatorStatement> statements = operatorStatementRepository
                    .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
            tasks.add(base(run, SettlementTaskType.APPROVE_RUN).autoConfirmedStatementNos(autoConfirmedNos(statements)).build());
        }
        return tasks;
    }

    // The runs of the given statements, by id, in one query.
    private Map<UUID, SettlementRun> runsOf(List<OperatorStatement> statements) {
        return settlementRunRepository.findAllById(statements.stream().map(OperatorStatement::getSettlementRunId).distinct().toList())
                .stream().collect(Collectors.toMap(SettlementRun::getSettlementRunId, Function.identity()));
    }

    // Numbers of the statements the system confirmed, so the approver can tell them from the operator's own (UNI-73 B9).
    private static List<String> autoConfirmedNos(List<OperatorStatement> statements) {
        return statements.stream().filter(s -> s.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED)
                .map(OperatorStatement::getStatementNo).toList();
    }

    // The run fields every task carries.
    private static SettlementTaskResponse.SettlementTaskResponseBuilder base(SettlementRun run, SettlementTaskType type) {
        return SettlementTaskResponse.builder()
                .taskType(type)
                .settlementRunId(run.getSettlementRunId())
                .runNo(run.getRunNo())
                .periodStart(run.getPeriodStart())
                .runVersion(run.getRunVersion())
                .runStatus(run.getStatus());
    }
}
