package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.ClearingProperties;
import vn.unipass.domain.clearing.StatementRevenueBreakdown;
import vn.unipass.dto.request.clearing.ConfirmStatementRequest;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.dto.response.clearing.StatementDetailResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.dto.response.clearing.StatementProgressResponse;
import vn.unipass.dto.response.clearing.StatementRouteItemResponse;
import vn.unipass.dto.response.clearing.StatementRouteTotalResponse;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementLine;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.repository.SettlementLineRepository;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.repository.StatementEvidenceRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.SettlementNotifier;
import vn.unipass.service.OperatorStatementService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationMailDetails;
import vn.unipass.service.calculator.StatementDeadlineCalculator;
import vn.unipass.service.calculator.StatementRouteTotalCalculator;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OperatorStatementServiceImpl implements OperatorStatementService {

    OperatorStatementRepository operatorStatementRepository;
    StatementEvidenceRepository statementEvidenceRepository;
    SettlementRunRepository settlementRunRepository;
    SettlementApprovalRepository settlementApprovalRepository;
    SettlementLineRepository settlementLineRepository;
    OrganizationRepository organizationRepository;
    PassAllocationJdbcRepository passAllocationJdbcRepository;
    EvidenceStorage evidenceStorage;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    SettlementRunMapper settlementRunMapper;
    SettlementLineEnricher settlementLineEnricher;
    StatementRevenueReader statementRevenueReader;
    ClearingProperties clearingProperties;
    TransactionTemplate transactionTemplate;
    EvidenceFileStore evidenceFileStore;
    Clock clock;
    SettlementNotifier settlementNotifier;

    // Reads a statement with its route breakdown, evidence files, lines and confirm deadline (srs-08 UP-CLR-19, 29, 30; UNI-69).
    @Override
    @Transactional(readOnly = true)
    public StatementDetailResponse getStatement(UUID operatorStatementId) {
        log.info("[OperatorStatementService.getStatement] Reading statement {}", operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationReadAccess(statement);

        Organization organization = organizationRepository.findById(statement.getOrganizationId()).orElse(null);
        SettlementRun run = settlementRunRepository.findById(statement.getSettlementRunId())
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        OffsetDateTime deadline = StatementDeadlineCalculator.deadlineOfStatement(run.getCalculatedAt(), run.getRunVersion(),
                statement.getRunVersion(), clearingProperties.autoConfirmDays());
        StatementRevenueBreakdown revenue = StatementRevenueReader.breakdownOf(
                statementRevenueReader.ofRunVersion(statement.getSettlementRunId(), statement.getRunVersion()), statement.getOrganizationId());
        OperatorStatementResponse statementResponse = settlementRunMapper.toStatement(statement, organization, deadline, revenue);

        List<StatementRouteItemResponse> routeItems = passAllocationJdbcRepository
                .findRouteBreakdownForRunAndOrganization(statement.getSettlementRunId(), statement.getOrganizationId());

        List<StatementEvidenceResponse> evidenceResponses = statementEvidenceRepository
                .findByOperatorStatementIdOrderByStatementEvidenceIdAsc(operatorStatementId).stream()
                .map(settlementRunMapper::toEvidence)
                .toList();

        List<SettlementLine> rawLines = settlementLineRepository
                .findBySettlementRunIdAndRunVersionAndOrganizationIdOrderBySettlementLineId(
                        statement.getSettlementRunId(), statement.getRunVersion(), statement.getOrganizationId());

        List<SettlementLineResponse> lineResponses = settlementLineEnricher.enrich(rawLines, organization);

        List<StatementRouteTotalResponse> routeTotals = StatementRouteTotalCalculator.of(lineResponses.stream()
                .map(line -> new StatementRouteTotalCalculator.Line(line.getRouteId(), line.getRouteCode(), line.getRouteName(),
                        line.getRevenueClass(), line.getDirection(), line.getAmountVnd(), line.getAiBoardings(),
                        line.getTotalDistanceM()))
                .toList()).stream().map(settlementRunMapper::toRouteTotal).toList();

        return StatementDetailResponse.builder()
                .statement(statementResponse)
                .routeItems(routeItems)
                .routeTotals(routeTotals)
                .evidenceFiles(evidenceResponses)
                .lines(lineResponses)
                .progress(buildProgress(run))
                .build();
    }

    // The run's current progress for the statement screen: an operator accountant sees only the own statement and no approvals (UNI-78 Q1, Q2, Q9, Q10).
    private StatementProgressResponse buildProgress(SettlementRun run) {
        Integer operatorOrganizationId = operatorCallerOrganizationId();
        List<OperatorStatement> statements = operatorStatementRepository
                .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion()).stream()
                .filter(s -> operatorOrganizationId == null || operatorOrganizationId.equals(s.getOrganizationId()))
                .toList();
        Map<Integer, Organization> organizations = organizationRepository
                .findAllById(statements.stream().map(OperatorStatement::getOrganizationId).distinct().toList()).stream()
                .collect(Collectors.toMap(Organization::getOrganizationId, Function.identity()));
        List<StatementProgressResponse.ProgressStatement> progressStatements = statements.stream()
                .map(s -> settlementRunMapper.toProgressStatement(s, organizations.get(s.getOrganizationId())))
                .toList();
        List<StatementProgressResponse.ProgressApproval> approvals = operatorOrganizationId != null
                ? List.of()
                : settlementApprovalRepository
                        .findBySettlementRunIdAndRunVersionOrderByStepNoAscDecidedAtAsc(run.getSettlementRunId(), run.getRunVersion())
                        .stream().map(settlementRunMapper::toProgressApproval).toList();
        boolean hasSubsidy = run.getTotalSubsidyVnd() != null && run.getTotalSubsidyVnd() > 0;
        return settlementRunMapper.toProgress(run, hasSubsidy, progressStatements, approvals);
    }

    // The caller's organization when the caller is a settlement party (an operator), otherwise null (UP-IAM-11).
    private Integer operatorCallerOrganizationId() {
        Integer callerOrg = currentUserService.currentOrganizationId();
        if (callerOrg == null) {
            return null;
        }
        return organizationRepository.findById(callerOrg)
                .filter(org -> Boolean.TRUE.equals(org.getIsSettlementParty()))
                .map(Organization::getOrganizationId)
                .orElse(null);
    }

    @Override
    @Transactional
    public StatementDetailResponse confirmStatement(UUID operatorStatementId, ConfirmStatementRequest request) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.confirmStatement] User {} confirms statement {}", caller, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);

        SettlementRun run = settlementRunRepository.findById(statement.getSettlementRunId())
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        if (run.getStatus() != SettlementRunStatus.CALCULATED || !statement.getRunVersion().equals(run.getRunVersion())) {
            log.warn("[OperatorStatementService.confirmStatement] Run is {}, statement version is {}, run version is {}",
                    run.getStatus(), statement.getRunVersion(), run.getRunVersion());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }
        if (statement.getStatus() != OperatorStatementStatus.DRAFT) {
            log.warn("[OperatorStatementService.confirmStatement] Statement {} is {}, not DRAFT",
                    statement.getStatementNo(), statement.getStatus());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }

        statement.setStatus(OperatorStatementStatus.CONFIRMED);
        statement.setConfirmedBy(caller);
        statement.setConfirmedAt(OffsetDateTime.now(clock));
        if (request != null && request.getComment() != null) {
            statement.setConfirmComment(request.getComment().trim());
        }
        statement.setUpdatedBy(caller);
        operatorStatementRepository.saveAndFlush(statement);

        notifyMakerStatementConfirmed(statement, run, "Kế toán " + organizationNameOf(statement) + " đã xác nhận");
        log.info("[OperatorStatementService.confirmStatement] Statement {} confirmed", statement.getStatementNo());
        systemLogService.log("OperatorStatementService", "confirmStatement", "INFO", "Statement confirmed: " + statement.getStatementNo());
        return getStatement(operatorStatementId);
    }

    // The operator disputes a DRAFT statement with a reason and at least one uploaded file (srs-08 UP-CLR-13, 33; QT §7 bước 3).
    @Override
    @Transactional
    public StatementDetailResponse disputeStatement(UUID operatorStatementId, DisputeStatementRequest request) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.disputeStatement] User {} disputes statement {}", caller, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);

        if (request == null || request.getComment() == null || request.getComment().trim().isEmpty()
                || request.getComment().length() > 500) {
            throw new AppException(ErrorCode.STATEMENT_DISPUTE_REASON_REQUIRED);
        }

        SettlementRun run = settlementRunRepository.findById(statement.getSettlementRunId())
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        if (run.getStatus() != SettlementRunStatus.CALCULATED || !statement.getRunVersion().equals(run.getRunVersion())) {
            log.warn("[OperatorStatementService.disputeStatement] Run is {}, statement version is {}, run version is {}",
                    run.getStatus(), statement.getRunVersion(), run.getRunVersion());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }
        if (statement.getStatus() != OperatorStatementStatus.DRAFT) {
            log.warn("[OperatorStatementService.disputeStatement] Statement {} is {}, not DRAFT",
                    statement.getStatementNo(), statement.getStatus());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }
        // A dispute needs at least one file besides the reason (QT §7 bước 3; UNI-73 B12).
        if (statementEvidenceRepository.countByOperatorStatementId(operatorStatementId) < 1) {
            log.warn("[OperatorStatementService.disputeStatement] Statement {} disputed without evidence", statement.getStatementNo());
            throw new AppException(ErrorCode.STATEMENT_DISPUTE_EVIDENCE_REQUIRED);
        }

        statement.setStatus(OperatorStatementStatus.DISPUTED);
        statement.setConfirmedBy(caller);
        statement.setConfirmedAt(OffsetDateTime.now(clock));
        statement.setConfirmComment(request.getComment().trim());
        statement.setUpdatedBy(caller);
        operatorStatementRepository.saveAndFlush(statement);

        // Tells the maker of the run that an operator rejected its statement and must be answered (UNI-81 B15, Q19; srs-08 UP-CLR-13, UP-CLR-22).
        String organizationName = organizationRepository.findById(statement.getOrganizationId())
                .map(organization -> organization.getOrganizationName()).orElse(statement.getStatementNo());
        settlementNotifier.toOperationsCenter(run, NotificationTemplateCode.SETTLEMENT_STATEMENT_DISPUTED,
                Map.of("organizationName", organizationName, "statementNo", statement.getStatementNo(), "runNo", run.getRunNo(),
                        "period", NotificationFormats.period(run.getPeriodStart(), run.getPeriodEnd()),
                        "version", String.valueOf(statement.getRunVersion()),
                        "disputedAt", NotificationFormats.dateTime(statement.getConfirmedAt()),
                        "evidenceCount", String.valueOf(statementEvidenceRepository.countByOperatorStatementId(operatorStatementId)),
                        "reason", statement.getConfirmComment()),
                statementLines(statement, run, organizationName)
                        .text("Thời điểm từ chối", NotificationFormats.dateTime(statement.getConfirmedAt()))
                        .text("Lý do từ chối", statement.getConfirmComment())
                        .text("Số bằng chứng", String.valueOf(statementEvidenceRepository.countByOperatorStatementId(operatorStatementId)))
                        .into(Map.of("settlementRunId", run.getSettlementRunId().toString(), "operatorStatementId", operatorStatementId.toString())));
        log.info("[OperatorStatementService.disputeStatement] Statement {} disputed: {}", statement.getStatementNo(),
                statement.getConfirmComment());
        systemLogService.log("OperatorStatementService", "disputeStatement", "INFO",
                "Statement disputed: " + statement.getStatementNo() + ", reason: " + statement.getConfirmComment());
        return getStatement(operatorStatementId);
    }

    // Refuses a write on a statement whose run was voided (UNI-88 Q11).
    private void requireRunNotVoid(OperatorStatement statement) {
        SettlementRun run = settlementRunRepository.findById(statement.getSettlementRunId())
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
    }

    // Attaches one file to a DRAFT statement of the caller's organization (srs-08 UP-CLR-29, 33).
    @Override
    @Transactional
    public StatementEvidenceResponse uploadEvidence(UUID operatorStatementId, MultipartFile file) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.uploadEvidence] User {} uploads evidence to statement {}", caller, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);
        requireRunNotVoid(statement);

        if (statement.getStatus() != OperatorStatementStatus.DRAFT) {
            log.warn("[OperatorStatementService.uploadEvidence] Statement {} is {}, cannot upload evidence",
                    statement.getStatementNo(), statement.getStatus());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }

        long currentCount = statementEvidenceRepository.countByOperatorStatementId(operatorStatementId);
        EvidenceFileStore.StoredFile stored = evidenceFileStore.validateAndStore(file, currentCount,
                "evidence/" + operatorStatementId + "/");

        OffsetDateTime now = OffsetDateTime.now(clock);
        StatementEvidence evidence = StatementEvidence.builder()
                .operatorStatementId(operatorStatementId)
                .runVersion(statement.getRunVersion())
                .fileName(stored.fileName())
                .contentType(stored.contentType())
                .sizeBytes(stored.sizeBytes())
                .storageKey(stored.storageKey())
                .sha256(stored.sha256())
                .uploadedBy(caller)
                .uploadedAt(now)
                .createdAt(now)
                .build();
        evidence = statementEvidenceRepository.saveAndFlush(evidence);

        log.info("[OperatorStatementService.uploadEvidence] Evidence uploaded: id={}, file={}, sha256={}",
                evidence.getStatementEvidenceId(), evidence.getFileName(), evidence.getSha256());
        systemLogService.log("OperatorStatementService", "uploadEvidence", "INFO",
                "Uploaded evidence " + evidence.getFileName() + " to statement " + statement.getStatementNo());
        return settlementRunMapper.toEvidence(evidence);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadEvidence(UUID operatorStatementId, Long evidenceId) {
        log.info("[OperatorStatementService.downloadEvidence] Downloading evidence {} for statement {}", evidenceId, operatorStatementId);
        StatementEvidence evidence = findReadableEvidence(operatorStatementId, evidenceId);

        Resource resource = evidenceStorage.loadAsResource(evidence.getStorageKey());
        return new DownloadedEvidence(resource, evidence.getFileName(), evidence.getContentType(), evidence.getSizeBytes());
    }

    // Gives a signed URL after the same organization check as the download, so the browser opens the file on the store (UNI-86 Q12).
    @Override
    @Transactional(readOnly = true)
    public EvidenceUrlResponse evidenceUrl(UUID operatorStatementId, Long evidenceId) {
        log.info("[OperatorStatementService.evidenceUrl] Signing evidence {} for statement {}", evidenceId, operatorStatementId);
        StatementEvidence evidence = findReadableEvidence(operatorStatementId, evidenceId);
        return evidenceStorage.createSignedUrl(evidence.getStorageKey());
    }

    // The evidence row of a statement the caller's organization may read (UP-IAM-11; UP-CLR-29).
    private StatementEvidence findReadableEvidence(UUID operatorStatementId, Long evidenceId) {
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationReadAccess(statement);
        return statementEvidenceRepository
                .findByOperatorStatementIdAndStatementEvidenceId(operatorStatementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
    }

    @Override
    @Transactional
    public void deleteEvidence(UUID operatorStatementId, Long evidenceId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.deleteEvidence] User {} deletes evidence {} for statement {}", caller, evidenceId, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);
        requireRunNotVoid(statement);

        if (statement.getStatus() != OperatorStatementStatus.DRAFT) {
            log.warn("[OperatorStatementService.deleteEvidence] Statement {} is {}, cannot delete evidence",
                    statement.getStatementNo(), statement.getStatus());
            throw new AppException(ErrorCode.EVIDENCE_LOCKED_AFTER_DISPUTE);
        }

        StatementEvidence evidence = statementEvidenceRepository
                .findByOperatorStatementIdAndStatementEvidenceId(operatorStatementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));

        statementEvidenceRepository.delete(evidence);
        statementEvidenceRepository.flush();
        evidenceStorage.delete(evidence.getStorageKey());

        log.info("[OperatorStatementService.deleteEvidence] Deleted evidence {}", evidenceId);
        systemLogService.log("OperatorStatementService", "deleteEvidence", "INFO",
                "Deleted evidence " + evidence.getFileName() + " from statement " + statement.getStatementNo());
    }

    // The system confirms the statements left unanswered past the window: DRAFT, current version of a CALCULATED run
    // (QT §7 bước 3, §13.2; UNI-73 B3, B4, B9). The confirming account is SYSTEM (Q2 (b) A). Each statement is confirmed in
    // its own transaction, so an operator who answers at the same moment (optimistic lock) only skips that one.
    @Override
    public int autoConfirmOverdueStatements() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        int days = clearingProperties.autoConfirmDays();
        OffsetDateTime cutoff = now.minusDays(days);
        log.info("[OperatorStatementService.autoConfirmOverdueStatements] Looking for DRAFT statements calculated before {}", cutoff);

        List<UUID> overdueIds = transactionTemplate.execute(status -> operatorStatementRepository.findOverdue(
                        SettlementRunStatus.CALCULATED, OperatorStatementStatus.DRAFT, cutoff).stream()
                .map(OperatorStatement::getOperatorStatementId).toList());
        List<String> confirmedNumbers = new ArrayList<>();
        if (overdueIds != null) {
            for (UUID id : overdueIds) {
                try {
                    String number = transactionTemplate.execute(status -> autoConfirmOne(id, now, days));
                    if (number != null) {
                        confirmedNumbers.add(number);
                    }
                } catch (RuntimeException e) {
                    log.warn("[OperatorStatementService.autoConfirmOverdueStatements] Statement {} skipped, the next scan retries: {}",
                            id, e.getMessage());
                }
            }
        }
        if (!confirmedNumbers.isEmpty()) {
            String numbers = String.join(", ", confirmedNumbers);
            log.info("[OperatorStatementService.autoConfirmOverdueStatements] Auto-confirmed {}", numbers);
            systemLogService.log("OperatorStatementService", "autoConfirmOverdueStatements", "INFO",
                    "Statements auto-confirmed after " + days + " days: " + numbers);
        }
        return confirmedNumbers.size();
    }

    // Confirms one statement by SYSTEM if it is still DRAFT; returns its number, or null when the operator already answered.
    private String autoConfirmOne(UUID operatorStatementId, OffsetDateTime now, int days) {
        OperatorStatement statement = operatorStatementRepository.findById(operatorStatementId).orElse(null);
        if (statement == null || statement.getStatus() != OperatorStatementStatus.DRAFT) {
            return null;
        }
        UUID system = UserAccount.SYSTEM_ACCOUNT_ID;
        statement.setStatus(OperatorStatementStatus.AUTO_CONFIRMED);
        statement.setConfirmedBy(system);
        statement.setConfirmedAt(now);
        statement.setConfirmComment("Hệ thống tự xác nhận do quá hạn xác nhận " + days + " ngày");
        statement.setUpdatedBy(system);
        operatorStatementRepository.saveAndFlush(statement);
        settlementRunRepository.findById(statement.getSettlementRunId()).ifPresent(run ->
                notifyMakerStatementConfirmed(statement, run, "Hệ thống đã tự xác nhận (quá hạn " + days + " ngày)"));
        return statement.getStatementNo();
    }

    // The first lines of a statement mail: which statement, whose, which run and period, and the stored figures; nothing is calculated (UNI-98 B9, Q13).
    private static NotificationMailDetails statementLines(OperatorStatement statement, SettlementRun run, String organizationName) {
        return NotificationMailDetails.create().text("Mã sao kê", statement.getStatementNo()).text("Đơn vị", organizationName)
                .text("Mã kỳ", run.getRunNo()).text("Kỳ đối soát", NotificationFormats.period(run.getPeriodStart(), run.getPeriodEnd()))
                .text("Phiên bản", String.valueOf(statement.getRunVersion()))
                .money("Doanh thu gộp", statement.getGrossRevenueVnd()).money("Trợ giá", statement.getSubsidyRevenueVnd())
                .money("Tiền mặt đã thu", statement.getCashCollectedVnd()).money("Khấu trừ", statement.getDeductionVnd())
                .money("Phải trả ròng", statement.getNetPayableVnd());
    }

    // Tells the maker a statement was confirmed, with the progress of the run; the last one also says the run can be submitted.
    // Source: UNI-81 B15, Q19; srs-08 UP-CLR-13, UP-CLR-14, UP-CLR-30.
    private void notifyMakerStatementConfirmed(OperatorStatement statement, SettlementRun run, String actorLine) {
        List<OperatorStatement> all = operatorStatementRepository
                .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
        long confirmed = all.stream().filter(s -> s.getStatus() == OperatorStatementStatus.CONFIRMED
                || s.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED).count();
        String comment = statement.getConfirmComment();
        settlementNotifier.toOperationsCenter(run, NotificationTemplateCode.SETTLEMENT_STATEMENT_CONFIRMED,
                Map.of("actorLine", actorLine, "statementNo", statement.getStatementNo(), "runNo", run.getRunNo(),
                        "period", NotificationFormats.period(run.getPeriodStart(), run.getPeriodEnd()),
                        "version", String.valueOf(statement.getRunVersion()),
                        "confirmedAt", NotificationFormats.dateTime(statement.getConfirmedAt()),
                        "commentLine", comment == null || comment.isBlank() || statement.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED
                                ? "" : " Ghi chú: " + comment + ".",
                        "confirmedCount", String.valueOf(confirmed), "totalCount", String.valueOf(all.size()),
                        "readyLine", confirmed == all.size() ? " Kỳ đã đủ điều kiện để trình duyệt." : ""),
                statementLines(statement, run, organizationRepository.findById(statement.getOrganizationId())
                        .map(organization -> organization.getOrganizationName()).orElse(statement.getStatementNo()))
                        .text("Thời điểm xác nhận", NotificationFormats.dateTime(statement.getConfirmedAt()))
                        .text("Ghi chú", statement.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED ? null : comment)
                        .text("Sao kê đã xác nhận", confirmed + "/" + all.size())
                        .into(Map.of("settlementRunId", run.getSettlementRunId().toString(), "operatorStatementId", statement.getOperatorStatementId().toString())));
    }

    // The organization name of a statement for a notification text; the statement number when the row is gone.
    private String organizationNameOf(OperatorStatement statement) {
        return organizationRepository.findById(statement.getOrganizationId())
                .map(Organization::getOrganizationName).orElse(statement.getStatementNo());
    }

    private OperatorStatement findStatement(UUID operatorStatementId) {
        return operatorStatementRepository.findById(operatorStatementId)
                .orElseThrow(() -> new AppException(ErrorCode.STATEMENT_NOT_FOUND));
    }

    private void checkOrganizationReadAccess(OperatorStatement statement) {
        Integer callerOrg = currentUserService.currentOrganizationId();
        if (callerOrg != null) {
            Organization org = organizationRepository.findById(callerOrg).orElse(null);
            boolean isOperator = org != null && Boolean.TRUE.equals(org.getIsSettlementParty());
            if (isOperator && !callerOrg.equals(statement.getOrganizationId())) {
                log.warn("[OperatorStatementService] Caller org {} cannot read statement of org {}",
                        callerOrg, statement.getOrganizationId());
                throw new AppException(ErrorCode.UNAUTHORIZED);
            }
        }
    }

    private void checkOrganizationWriteAccess(OperatorStatement statement) {
        Integer callerOrg = currentUserService.currentOrganizationId();
        if (callerOrg == null || !callerOrg.equals(statement.getOrganizationId())) {
            log.warn("[OperatorStatementService] Caller org {} cannot confirm/dispute statement of org {}",
                    callerOrg, statement.getOrganizationId());
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
    }
}
