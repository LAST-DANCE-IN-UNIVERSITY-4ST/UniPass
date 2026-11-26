package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import vn.unipass.config.ClearingProperties;
import vn.unipass.domain.clearing.SettlementCalculation.StatementFigures;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.entity.Organization;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.NotificationRecipientResolver;
import vn.unipass.service.SettlementNotifier;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationMailDetails;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.calculator.SettlementNumbers;
import vn.unipass.service.calculator.StatementDeadlineCalculator;

/**
 * Builds the notification texts of a settlement run from the run's own figures and sends them to every party involved.
 * Nobody is told twice for one step, and the person who acted is never told about the own action.
 * Source: .vibe/UNI-81/SPECS.md B15, Q7, Q19, Q21; docs/specs/kien/srs-08-bu-tru.md UP-CLR-13, 14, 22, 26, 27, 30, 32.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementNotifierImpl implements SettlementNotifier {

    private static final String PERMISSION_READ = "SETTLEMENT:READ";

    NotificationPublisher notificationPublisher;
    NotificationRecipientResolver recipientResolver;
    StaffRepository staffRepository;
    OrganizationRepository organizationRepository;
    OperatorStatementRepository operatorStatementRepository;
    SettlementApprovalRepository settlementApprovalRepository;
    ClearingProperties clearingProperties;
    Clock clock;

    // Each operator accountant hears about the own new statement: the figures and the deadline (UP-CLR-13, UP-CLR-30).
    @Override
    public void calculated(SettlementRun run, List<StatementFigures> statements) {
        String period = periodOf(run);
        String deadline = NotificationFormats.dateTime(
                StatementDeadlineCalculator.deadline(run.getCalculatedAt(), clearingProperties.autoConfirmDays()));
        Map<String, UUID> statementIds = new java.util.HashMap<>();
        for (OperatorStatement saved : statementsOf(run)) {
            statementIds.put(saved.getStatementNo(), saved.getOperatorStatementId());
        }
        for (StatementFigures figure : statements) {
            String organizationName = organizationRepository.findById(figure.party().organizationId())
                    .map(Organization::getOrganizationName).orElse(figure.party().organizationCode());
            String statementNo = SettlementNumbers.statementNo(run.getRunNo(), figure.party().organizationCode(), run.getRunVersion());
            for (UUID accountant : recipientResolver.statementAccountants(List.of(figure.party().organizationId()))) {
                notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_STATEMENT_READY, accountant,
                        Map.of("runNo", run.getRunNo(), "period", period, "version", String.valueOf(run.getRunVersion()),
                                "statementNo", statementNo, "organizationName", organizationName, "deadline", deadline),
                        Map.of("gross", figure.grossRevenueVnd(), "netPayable", figure.netPayableVnd()),
                        NotificationMailDetails.create().text("Mã sao kê", statementNo).text("Đơn vị", organizationName)
                                .text("Mã kỳ", run.getRunNo()).text("Kỳ đối soát", period)
                                .money("Doanh thu gộp", figure.grossRevenueVnd()).money("Trợ giá", figure.subsidyRevenueVnd())
                                .money("Tiền mặt đã thu", figure.cashCollectedVnd()).money("Khấu trừ", figure.deductionVnd())
                                .money("Phải trả ròng", figure.netPayableVnd()).text("Hạn xác nhận", deadline)
                                .into(statementPayloadOf(run, statementIds.get(statementNo)))));
            }
        }
        log.info("[SettlementNotifier.calculated] run={} statements={}", run.getRunNo(), statements.size());
    }

    // The step-1 approvers are asked; everyone else involved is informed, each once (UP-CLR-14, UP-CLR-32).
    @Override
    public void submitted(SettlementRun run) {
        List<UUID> approvers = askApprovers(run, (short) 1);
        Set<UUID> told = new LinkedHashSet<>(approvers);
        told.add(run.getCalculatedBy());
        String period = periodOf(run);
        String maker = nameOf(run.getCalculatedBy(), "người lập kỳ");
        String submittedAt = NotificationFormats.dateTime(OffsetDateTime.now(clock));
        Map<String, Long> money = Map.of("gross", run.getTotalGrossRevenueVnd(), "netPayable", run.getTotalNetPayableVnd());
        for (OperatorStatement statement : statementsOf(run)) {
            String organizationName = organizationRepository.findById(statement.getOrganizationId())
                    .map(Organization::getOrganizationName).orElse(statement.getStatementNo());
            String audienceLine = " Sao kê " + statement.getStatementNo() + " của " + organizationName + " nằm trong kỳ này: doanh thu "
                    + NotificationRenderer.formatMoney(statement.getGrossRevenueVnd()) + ", thực nhận "
                    + NotificationRenderer.formatMoney(statement.getNetPayableVnd()) + ".";
            for (UUID accountant : recipientResolver.statementAccountants(List.of(statement.getOrganizationId()))) {
                if (told.add(accountant)) {
                    publishSubmitted(accountant, run, period, maker, submittedAt, audienceLine, money);
                }
            }
        }
        for (UUID member : operationsCenter(run)) {
            if (told.add(member)) {
                publishSubmitted(member, run, period, maker, submittedAt, "", money);
            }
        }
        log.info("[SettlementNotifier.submitted] run={} told={}", run.getRunNo(), told.size());
    }

    // Every other party is told who signed and where the run stands (UP-CLR-27); a finished step 1 asks the step-2 approvers.
    @Override
    public void approvalSigned(SettlementRun run, UUID actorUserAccountId, String actorName, String actorOrganization, short step,
            String comment, ApprovalOutcome outcome) {
        Set<UUID> related = relatedParties(run, actorUserAccountId);
        String commentLine = comment == null || comment.isBlank() ? "" : " Ghi chú: " + comment.strip() + ".";
        String decidedAt = NotificationFormats.dateTime(OffsetDateTime.now(clock));
        if (outcome == ApprovalOutcome.FINAL) {
            for (UUID recipient : related) {
                notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_APPROVED, recipient,
                        Map.of("runNo", run.getRunNo(), "period", periodOf(run), "version", String.valueOf(run.getRunVersion()),
                                "approverName", actorName, "approverOrg", actorOrganization, "decidedAt", decidedAt,
                                "commentLine", commentLine),
                        Map.of("gross", run.getTotalGrossRevenueVnd(), "netPayable", run.getTotalNetPayableVnd()),
                        runFigures(runLines(run), run).text("Người duyệt", actorName).text("Đơn vị", actorOrganization)
                                .text("Thời điểm duyệt", decidedAt).text("Ghi chú", comment).into(payloadOf(run))));
            }
            log.info("[SettlementNotifier.approvalSigned] run={} final, told={}", run.getRunNo(), related.size());
            return;
        }
        String statusLine = "Cấp " + step + " còn chờ thêm người duyệt.";
        if (outcome == ApprovalOutcome.LEVEL_ONE_DONE) {
            List<UUID> nextApprovers = askApprovers(run, (short) 2);
            related.removeAll(nextApprovers);
            statusLine = "Kỳ đã qua cấp 1 và đang chờ duyệt cấp 2.";
        }
        for (UUID recipient : related) {
            notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_STEP_APPROVED, recipient,
                    Map.of("runNo", run.getRunNo(), "period", periodOf(run), "version", String.valueOf(run.getRunVersion()),
                            "step", String.valueOf(step), "approverName", actorName, "approverOrg", actorOrganization,
                            "decidedAt", decidedAt, "commentLine", commentLine, "statusLine", statusLine),
                    runFigures(runLines(run).text("Cấp duyệt", String.valueOf(step)), run).text("Người ký", actorName)
                            .text("Đơn vị", actorOrganization).text("Thời điểm", decidedAt).text("Ghi chú", comment)
                            .into(payloadOf(run))));
        }
        log.info("[SettlementNotifier.approvalSigned] run={} step={} outcome={} told={}", run.getRunNo(), step, outcome, related.size());
    }

    // Every other party is told who rejected, why, and what happens next; the maker is told to recalculate (UP-CLR-22).
    @Override
    public void rejected(SettlementRun run, UUID actorUserAccountId, String rejectedBy, String reason) {
        Set<UUID> related = relatedParties(run, actorUserAccountId);
        String decidedAt = NotificationFormats.dateTime(OffsetDateTime.now(clock));
        for (UUID recipient : related) {
            String nextLine = recipient.equals(run.getCalculatedBy())
                    ? "Bạn cần tính lại kỳ rồi trình duyệt lại từ cấp 1."
                    : "Người lập kỳ sẽ tính lại kỳ và trình duyệt lại từ cấp 1.";
            notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_REJECTED, recipient,
                    Map.of("runNo", run.getRunNo(), "period", periodOf(run), "version", String.valueOf(run.getRunVersion()),
                            "rejectedBy", rejectedBy, "decidedAt", decidedAt, "reason", reason, "nextLine", nextLine),
                    runFigures(runLines(run), run).text("Người từ chối", rejectedBy).text("Thời điểm", decidedAt)
                            .text("Lý do từ chối", reason).into(payloadOf(run))));
        }
        log.info("[SettlementNotifier.rejected] run={} told={}", run.getRunNo(), related.size());
    }

    // The same event for the maker and the operations center staff who can read settlements, each once.
    @Override
    public void toOperationsCenter(SettlementRun run, NotificationTemplateCode code, Map<String, String> text, Map<String, Object> payload) {
        for (UUID member : operationsCenter(run)) {
            notificationPublisher.publish(NotificationEvent.forStaff(code, member, text, payload));
        }
    }

    // Asks the accounts that may approve the step; returns them so the caller can leave them out of a second message.
    private List<UUID> askApprovers(SettlementRun run, short step) {
        String subsidyLine = run.getTotalSubsidyVnd() > 0
                ? ", trong đó trợ giá " + NotificationRenderer.formatMoney(run.getTotalSubsidyVnd()) : "";
        String maker = nameOf(run.getCalculatedBy(), "người lập kỳ");
        List<UUID> approvers = recipientResolver.settlementApprovers(run, step);
        for (UUID approver : approvers) {
            notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_PENDING_APPROVAL, approver,
                    Map.of("runNo", run.getRunNo(), "period", periodOf(run), "version", String.valueOf(run.getRunVersion()),
                            "step", String.valueOf(step), "makerName", maker, "subsidyLine", subsidyLine),
                    Map.of("gross", run.getTotalGrossRevenueVnd(), "netPayable", run.getTotalNetPayableVnd()),
                    runFigures(runLines(run).text("Cấp duyệt", String.valueOf(step)), run).text("Người lập kỳ", maker)
                            .into(payloadOf(run))));
        }
        return approvers;
    }

    private void publishSubmitted(UUID recipient, SettlementRun run, String period, String maker, String submittedAt, String audienceLine,
            Map<String, Long> money) {
        notificationPublisher.publish(NotificationEvent.forStaff(NotificationTemplateCode.SETTLEMENT_SUBMITTED, recipient,
                Map.of("runNo", run.getRunNo(), "period", period, "version", String.valueOf(run.getRunVersion()), "makerName", maker,
                        "submittedAt", submittedAt, "audienceLine", audienceLine),
                money, runFigures(runLines(run), run).text("Người lập kỳ", maker).text("Thời điểm trình", submittedAt)
                        .into(payloadOf(run))));
    }

    // Everyone involved in the run, once, without the actor: the maker, the operations center staff, the people who already decided
    // this version, and the operator accountants whose statements are in the run.
    private Set<UUID> relatedParties(SettlementRun run, UUID actor) {
        Set<UUID> related = new LinkedHashSet<>(operationsCenter(run));
        for (SettlementApproval approval : settlementApprovalRepository
                .findBySettlementRunIdAndRunVersionOrderByStepNoAscDecidedAtAsc(run.getSettlementRunId(), run.getRunVersion())) {
            related.add(approval.getDecidedBy());
        }
        List<Integer> organizationIds = statementsOf(run).stream().map(OperatorStatement::getOrganizationId).distinct().toList();
        related.addAll(recipientResolver.statementAccountants(organizationIds));
        if (actor != null) {
            related.remove(actor);
        }
        return related;
    }

    // The maker and the active staff of the maker's organization who can read settlements.
    private Set<UUID> operationsCenter(SettlementRun run) {
        Set<UUID> members = new LinkedHashSet<>();
        members.add(run.getCalculatedBy());
        staffRepository.findById(run.getCalculatedBy()).ifPresent(maker ->
                members.addAll(recipientResolver.permissionHoldersInOrganization(PERMISSION_READ, maker.getOrganizationId())));
        return members;
    }

    private List<OperatorStatement> statementsOf(SettlementRun run) {
        return operatorStatementRepository.findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
    }

    private String nameOf(UUID userAccountId, String fallback) {
        return staffRepository.findById(userAccountId).map(staff -> staff.getFullName()).orElse(fallback);
    }

    // The first lines of every run mail: which run, which period, which version (UNI-98 Q13).
    private static NotificationMailDetails runLines(SettlementRun run) {
        return NotificationMailDetails.create().text("Mã kỳ", run.getRunNo()).text("Kỳ đối soát", periodOf(run))
                .text("Phiên bản", String.valueOf(run.getRunVersion()));
    }

    // The stored totals of the run, written as money; nothing is calculated here (UNI-98 B9, Q13).
    private static NotificationMailDetails runFigures(NotificationMailDetails lines, SettlementRun run) {
        return lines.money("Tổng doanh thu", run.getTotalGrossRevenueVnd()).money("Trợ giá", run.getTotalSubsidyVnd())
                .money("Phải trả ròng", run.getTotalNetPayableVnd());
    }

    private static String periodOf(SettlementRun run) {
        return NotificationFormats.period(run.getPeriodStart(), run.getPeriodEnd());
    }

    // The run id plus the id of the statement the notification is about, so the mail and the bell open that statement (UNI-98 Q4 A).
    private static Map<String, Object> statementPayloadOf(SettlementRun run, UUID operatorStatementId) {
        return operatorStatementId == null
                ? payloadOf(run)
                : Map.of("settlementRunId", run.getSettlementRunId().toString(), "operatorStatementId", operatorStatementId.toString());
    }

    private static Map<String, Object> payloadOf(SettlementRun run) {
        return Map.of("settlementRunId", run.getSettlementRunId().toString());
    }
}
