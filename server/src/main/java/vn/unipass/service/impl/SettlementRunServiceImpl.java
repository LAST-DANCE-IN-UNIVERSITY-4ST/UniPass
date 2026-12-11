package vn.unipass.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.domain.auth.RoleGrantValidity;
import vn.unipass.domain.clearing.StatementRevenueBreakdown;
import vn.unipass.domain.clearing.PassAllocationWindow;
import vn.unipass.domain.clearing.SettlementCalculation;
import vn.unipass.domain.clearing.SettlementCalculation.LineDraft;
import vn.unipass.domain.clearing.SettlementCalculation.StatementFigures;
import vn.unipass.domain.clearing.SettlementParty;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SubsidyLine;
import vn.unipass.dto.request.clearing.ApproveSettlementRunRequest;
import vn.unipass.dto.request.clearing.CreateSettlementRunRequest;
import vn.unipass.dto.request.clearing.RejectSettlementRunRequest;
import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.SettlementApprovalResponse;
import vn.unipass.dto.response.clearing.SettlementLineResponse;
import vn.unipass.dto.response.clearing.SettlementRunDetailResponse;
import vn.unipass.dto.response.clearing.SettlementRunSummaryResponse;
import vn.unipass.entity.ApprovalPolicy;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.entity.SettlementLine;
import vn.unipass.enums.RevenueClass;
import vn.unipass.config.ClearingProperties;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.storage.EvidenceUrlResponse;
import vn.unipass.dto.response.clearing.SettlementRunComparisonResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.entity.Route;
import vn.unipass.entity.Staff;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.ApprovalDecision;
import vn.unipass.enums.FundingSource;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementDirection;
import vn.unipass.enums.SettlementPeriodType;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementRunType;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.repository.ApprovalPolicyRepository;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.SettlementApprovalRepository;
import vn.unipass.repository.SettlementLineRepository;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.repository.RouteRepository;
import vn.unipass.repository.StaffRepository;
import vn.unipass.repository.StatementEvidenceRepository;
import vn.unipass.repository.UserRoleRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.FreeTicketSubsidy;
import vn.unipass.service.PassAllocation;
import vn.unipass.service.PassAllocationService;
import vn.unipass.service.RideQuery;
import vn.unipass.service.SettlementRunService;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.NotificationRecipientResolver;
import vn.unipass.service.SettlementNotifier;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.SettlementApprovalCalculator;
import vn.unipass.service.calculator.SettlementCalculator;
import vn.unipass.service.calculator.SettlementVersionComparator;
import vn.unipass.service.calculator.StatementDeadlineCalculator;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.calculator.NotificationRenderer;
import vn.unipass.service.calculator.SettlementNumbers;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementRunServiceImpl implements SettlementRunService {

    private static final String SERVICE = "SettlementRunService";
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    // Formula version of the allocations the run takes (08 §4.3; UNI-66 Q5).
    private static final String FORMULA_VERSION = "DTI_QD3316_2025_v1";
    // Hash of a run that is not calculated yet, unlike the hash of an empty input (UNI-66 Q5).
    private static final String NOT_CALCULATED_HASH = "0".repeat(64);
    private static final short FIRST_VERSION = 1;
    private static final int MAX_PAGE_SIZE = 100;
    // Permission that lets a user void a run (UNI-88 Q7).
    private static final String VOID_PERMISSION = "SETTLEMENT:VOID";

    SettlementRunRepository settlementRunRepository;
    OperatorStatementRepository operatorStatementRepository;
    SettlementLineRepository settlementLineRepository;
    OrganizationRepository organizationRepository;
    RouteRepository routeRepository;
    ApprovalPolicyRepository approvalPolicyRepository;
    SettlementApprovalRepository settlementApprovalRepository;
    StaffRepository staffRepository;
    UserRoleRepository userRoleRepository;
    SettlementRunRejectHelper settlementRunRejectHelper;
    StatementEvidenceRepository statementEvidenceRepository;
    EvidenceStorage evidenceStorage;
    EvidenceFileStore evidenceFileStore;
    ClearingProperties clearingProperties;
    PassAllocation passAllocation;
    PassAllocationService passAllocationService;
    FreeTicketSubsidy freeTicketSubsidy;
    RideQuery rideQuery;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    SettlementRunMapper settlementRunMapper;
    SettlementLineEnricher settlementLineEnricher;
    StatementRevenueReader statementRevenueReader;
    Clock clock;
    SettlementNotifier settlementNotifier;

    // Opens the REGULAR monthly run of a past or current month in DRAFT, version 1 (UP-CLR-17, 23, 24; Q5, Q7).
    @Override
    @Transactional
    public SettlementRunDetailResponse createMonthlyRun(CreateSettlementRunRequest request) {
        UUID maker = currentUserService.currentUserId();
        YearMonth month = YearMonth.parse(request.getPeriodMonth());
        log.info("[SettlementRunService.createMonthlyRun] User {} opens the run of {}", maker, month);
        if (month.isAfter(YearMonth.from(clock.instant().atZone(VIETNAM)))) {
            log.warn("[SettlementRunService.createMonthlyRun] {} has not started yet in Vietnam time", month);
            throw new AppException(ErrorCode.SETTLEMENT_PERIOD_IN_FUTURE);
        }
        LocalDate periodStart = month.atDay(1);
        if (settlementRunRepository.existsByRunTypeAndPeriodTypeAndPeriodStartAndStatusNot(SettlementRunType.REGULAR,
                SettlementPeriodType.MONTHLY, periodStart, SettlementRunStatus.VOID)) {
            log.warn("[SettlementRunService.createMonthlyRun] {} already has a regular run", month);
            throw new AppException(ErrorCode.SETTLEMENT_RUN_ALREADY_EXISTS);
        }
        SettlementRun run = SettlementRun.builder()
                .settlementRunId(UUID.randomUUID())
                .runNo(SettlementNumbers.runNo(periodStart, settlementRunRepository.countByPeriodStart(periodStart) + 1))
                .runType(SettlementRunType.REGULAR)
                .periodType(SettlementPeriodType.MONTHLY)
                .periodStart(periodStart)
                .periodEnd(month.atEndOfMonth())
                .runVersion(FIRST_VERSION)
                .status(SettlementRunStatus.DRAFT)
                .inputDataHash(NOT_CALCULATED_HASH)
                .formulaVersion(FORMULA_VERSION)
                .totalGrossRevenueVnd(0L)
                .totalCashCollectedVnd(0L)
                .totalDeductionVnd(0L)
                .totalNetPayableVnd(0L)
                .totalSubsidyVnd(0L)
                .calculatedBy(maker)
                .createdBy(maker)
                .updatedBy(maker)
                .build();
        try {
            settlementRunRepository.saveAndFlush(run);
        } catch (DataIntegrityViolationException exception) {
            // Another maker opened the same month at the same moment: the V20 unique index caught it (UP-CLR-17).
            log.warn("[SettlementRunService.createMonthlyRun] {} was opened concurrently", month);
            throw new AppException(ErrorCode.SETTLEMENT_RUN_ALREADY_EXISTS);
        }
        log.info("[SettlementRunService.createMonthlyRun] Opened run {} ({})", run.getRunNo(), run.getSettlementRunId());
        systemLogService.log(SERVICE, "createMonthlyRun", "INFO", "Settlement run opened: " + run.getRunNo());
        return detailOf(run);
    }

    // Runs the DTi allocation job for windows ending in this period so calculateRun can read them (08 §6 bước 3; UNI-32 Q3(1)).
    @Override
    @Transactional
    public SettlementRunDetailResponse runAllocationJob(UUID settlementRunId) {
        UUID caller = currentUserService.currentUserId();
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        log.info("[SettlementRunService.runAllocationJob] User {} runs allocation job for {} asOf={}",
                caller, run.getRunNo(), run.getPeriodEnd());
        try {
            passAllocationService.allocateDueWindows(run.getPeriodEnd());
        } catch (AppException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            log.error("[SettlementRunService.runAllocationJob] Allocation job failed for {}", run.getRunNo(), exception);
            throw new AppException(ErrorCode.SETTLEMENT_ALLOCATION_JOB_FAILED);
        }
        systemLogService.log(SERVICE, "runAllocationJob", "INFO",
                "Allocation job as of " + run.getPeriodEnd() + " for run " + run.getRunNo());
        return detailOf(run);
    }

    // DRAFT → CALCULATED in one transaction: lines, statements, totals, input hash, allocations marked (srs-08 §3.3; §2.1).
    @Override
    @Transactional
    public SettlementRunDetailResponse calculateRun(UUID settlementRunId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.calculateRun] User {} calculates run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findForUpdate(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        if (!run.getCreatedBy().equals(caller)) {
            log.warn("[SettlementRunService.calculateRun] User {} is not the maker of {}", caller, run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_MAKER);
        }
        if (run.getStatus() != SettlementRunStatus.DRAFT) {
            log.warn("[SettlementRunService.calculateRun] Run {} is {}, not DRAFT", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_DRAFT);
        }

        List<PassAllocationWindow> windows = passAllocation.windowsForRun(settlementRunId, run.getPeriodStart(), run.getPeriodEnd());
        List<SingleRideFare> fares = rideQuery.singleRideFares(run.getPeriodStart(), run.getPeriodEnd());
        List<SettlementParty> parties = organizationRepository.findByIsSettlementPartyTrueOrderByOrganizationCode().stream()
                .map(organization -> new SettlementParty(organization.getOrganizationId(), organization.getOrganizationCode()))
                .toList();
        SettlementCalculation calculation = calculationOf(run, windows, fares, parties);

        Map<Integer, UUID> statementIds = writeStatements(run, calculation.statements(), caller);
        writeLines(run, calculation.lines(), statementIds);
        run.setTotalGrossRevenueVnd(calculation.totalGrossRevenueVnd());
        run.setTotalSubsidyVnd(calculation.totalSubsidyVnd());
        run.setTotalCashCollectedVnd(calculation.totalCashCollectedVnd());
        run.setTotalDeductionVnd(calculation.totalDeductionVnd());
        run.setTotalNetPayableVnd(calculation.totalNetPayableVnd());
        run.setInputDataHash(SettlementCalculator.inputDataHash(calculation.acceptedAllocationIds(), calculation.rideIds()));
        run.setCalculatedAt(OffsetDateTime.now(clock));
        run.setStatus(SettlementRunStatus.CALCULATED);
        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);
        passAllocation.markIncluded(settlementRunId, calculation.acceptedAllocationIds());
        settlementNotifier.calculated(run, calculation.statements());

        log.info("[SettlementRunService.calculateRun] Run {} calculated: {} lines, {} statements, {} windows, {} rides",
                run.getRunNo(), calculation.lines().size(), calculation.statements().size(),
                calculation.acceptedAllocationIds().size(), calculation.rideIds().size());
        systemLogService.log(SERVICE, "calculateRun", "INFO", "Settlement run calculated: " + run.getRunNo()
                + ", lines " + calculation.lines().size() + ", statements " + calculation.statements().size());
        return detailOf(run);
    }

    // Reads one run with its current version (UNI-66 Q11 (b)). An operator accountant gets the header and the own
    // organization's statements and lines only, and a run without a statement of the organization is not found (UNI-73 B24, B25, Q19).
    @Override
    @Transactional(readOnly = true)
    public SettlementRunDetailResponse getRun(UUID settlementRunId) {
        log.info("[SettlementRunService.getRun] Reading run {}", settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        Integer operatorOrganizationId = operatorScopeOrganizationId();
        SettlementRunDetailResponse detail;
        if (operatorOrganizationId == null) {
            detail = detailOf(run);
        } else {
            if (operatorStatementRepository
                    .findBySettlementRunIdAndOrganizationIdOrderByRunVersionDesc(settlementRunId, operatorOrganizationId).isEmpty()) {
                log.warn("[SettlementRunService.getRun] Run {} has no statement of organization {}", run.getRunNo(), operatorOrganizationId);
                throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND);
            }
            detail = detailOfOrganization(run, operatorOrganizationId);
        }
        log.info("[SettlementRunService.getRun] Run {} has {} statements and {} lines", run.getRunNo(),
                detail.getStatements().size(), detail.getLines().size());
        return detail;
    }

    // Lists runs, latest period first; page from 0, size 1 to 100 (UNI-66 Q11 (a)).
    @Override
    @Transactional(readOnly = true)
    public PageResponse<SettlementRunSummaryResponse> listRuns(int page, int size) {
        log.info("[SettlementRunService.listRuns] Listing runs, page {} size {}", page, size);
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            log.warn("[SettlementRunService.listRuns] Page {} size {} is out of range", page, size);
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        Integer operatorOrganizationId = operatorScopeOrganizationId();
        Page<SettlementRun> runs = (operatorOrganizationId == null)
                ? settlementRunRepository.findAllByOrderByPeriodStartDescCreatedAtDesc(PageRequest.of(page, size))
                : settlementRunRepository.findOfOrganization(operatorOrganizationId, PageRequest.of(page, size));
        log.info("[SettlementRunService.listRuns] Found {} runs in total", runs.getTotalElements());
        List<SettlementRunSummaryResponse> items = runs
                .map(operatorOrganizationId == null ? settlementRunMapper::toSummary : settlementRunMapper::toHeader).getContent();
        // The screen hides the VOID runs while voiding is switched off, so every run carries the switch (UNI-88 follow-up).
        boolean voidEnabled = Boolean.TRUE.equals(clearingProperties.voidEnabled());
        items.forEach(item -> item.setVoidEnabled(voidEnabled));
        return PageResponse.<SettlementRunSummaryResponse>builder()
                .page(page)
                .size(size)
                .totalElements(runs.getTotalElements())
                .totalPages(runs.getTotalPages())
                .items(items)
                .build();
    }

    // Recalculates a run: increments RunVersion, supersedes earlier statements, writes new DRAFT statements and lines (srs-08 UP-CLR-14, 20).
    @Override
    @Transactional
    public SettlementRunDetailResponse recalculateRun(UUID settlementRunId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.recalculateRun] User {} recalculates run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findForUpdate(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        if (!run.getCreatedBy().equals(caller)) {
            log.warn("[SettlementRunService.recalculateRun] User {} is not the maker of {}", caller, run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_MAKER);
        }
        if (run.getStatus() != SettlementRunStatus.CALCULATED && run.getStatus() != SettlementRunStatus.REJECTED) {
            log.warn("[SettlementRunService.recalculateRun] Run {} is {}, cannot recalculate", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_RECALCULABLE);
        }

        short currentVersion = run.getRunVersion();
        List<OperatorStatement> currentStatements = operatorStatementRepository
                .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), currentVersion);
        for (OperatorStatement statement : currentStatements) {
            statement.setStatus(OperatorStatementStatus.SUPERSEDED);
            statement.setUpdatedBy(caller);
        }
        operatorStatementRepository.saveAllAndFlush(currentStatements);

        short newVersion = (short) (currentVersion + 1);
        run.setRunVersion(newVersion);
        settlementRunRepository.saveAndFlush(run);

        List<PassAllocationWindow> windows = passAllocation.windowsForRun(settlementRunId, run.getPeriodStart(), run.getPeriodEnd());
        List<SingleRideFare> fares = rideQuery.singleRideFares(run.getPeriodStart(), run.getPeriodEnd());
        List<SettlementParty> parties = organizationRepository.findByIsSettlementPartyTrueOrderByOrganizationCode().stream()
                .map(organization -> new SettlementParty(organization.getOrganizationId(), organization.getOrganizationCode()))
                .toList();
        SettlementCalculation calculation = calculationOf(run, windows, fares, parties);

        Map<Integer, UUID> statementIds = writeStatements(run, calculation.statements(), caller);
        writeLines(run, calculation.lines(), statementIds);
        run.setTotalGrossRevenueVnd(calculation.totalGrossRevenueVnd());
        run.setTotalSubsidyVnd(calculation.totalSubsidyVnd());
        run.setTotalCashCollectedVnd(calculation.totalCashCollectedVnd());
        run.setTotalDeductionVnd(calculation.totalDeductionVnd());
        run.setTotalNetPayableVnd(calculation.totalNetPayableVnd());
        run.setInputDataHash(SettlementCalculator.inputDataHash(calculation.acceptedAllocationIds(), calculation.rideIds()));
        run.setCalculatedAt(OffsetDateTime.now(clock));
        run.setStatus(SettlementRunStatus.CALCULATED);
        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);
        passAllocation.markIncluded(settlementRunId, calculation.acceptedAllocationIds());
        settlementNotifier.calculated(run, calculation.statements());

        log.info("[SettlementRunService.recalculateRun] Run {} recalculated to version {}: {} lines, {} statements",
                run.getRunNo(), newVersion, calculation.lines().size(), calculation.statements().size());
        systemLogService.log(SERVICE, "recalculateRun", "INFO",
                "Settlement run recalculated: " + run.getRunNo() + " (version " + newVersion + ")");
        return detailOf(run);
    }

    // Voids a run from any status and gives its allocations back, in one transaction. Nothing is deleted (UNI-88 B1 to B8, Q1, Q4, Q6, Q8, Q12).
    @Override
    @Transactional
    public SettlementRunDetailResponse voidRun(UUID settlementRunId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.voidRun] User {} voids run {}", caller, settlementRunId);
        if (!Boolean.TRUE.equals(clearingProperties.voidEnabled())) {
            log.warn("[SettlementRunService.voidRun] Voiding a run is switched off");
            throw new AppException(ErrorCode.SETTLEMENT_RUN_VOID_DISABLED);
        }
        SettlementRun run = settlementRunRepository.findForUpdate(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        if (run.getStatus() == SettlementRunStatus.VOID) {
            log.warn("[SettlementRunService.voidRun] Run {} is already void", run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_VOIDED);
        }
        if (settlementRunRepository.existsByAdjustsRunIdAndStatusNot(settlementRunId, SettlementRunStatus.VOID)) {
            log.warn("[SettlementRunService.voidRun] Run {} still has an adjustment run pointing at it", run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_HAS_ADJUSTMENT);
        }

        SettlementRunStatus previousStatus = run.getStatus();
        int released = passAllocation.releaseFromRun(settlementRunId);
        int subsidyReleased = freeTicketSubsidy.voidForRun(settlementRunId);
        run.setStatus(SettlementRunStatus.VOID);
        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);

        log.info("[SettlementRunService.voidRun] Run {} voided (was {}), {} allocation(s) and {} subsidy calculation(s) released",
                run.getRunNo(), previousStatus, released, subsidyReleased);
        systemLogService.log(SERVICE, "voidRun", "INFO", "Settlement run voided: " + run.getRunNo() + " (was " + previousStatus
                + "), released " + released + " allocation(s) by " + caller);
        return detailOf(run);
    }

    // Lists statements of a run, optionally for a specific version, scoped by organization if caller has OWN_ORGANIZATION (UP-CLR-20, UP-IAM-11).
    @Override
    @Transactional(readOnly = true)
    public List<OperatorStatementResponse> listStatements(UUID settlementRunId, Short version) {
        log.info("[SettlementRunService.listStatements] Reading statements of run {}, version {}", settlementRunId, version);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        short targetVersion = (version != null) ? version : run.getRunVersion();
        Integer callerOrg = operatorScopeOrganizationId();

        List<OperatorStatement> statements;
        if (callerOrg != null) {
            statements = operatorStatementRepository
                    .findBySettlementRunIdAndOrganizationIdAndRunVersionOrderByStatementNo(settlementRunId, callerOrg, targetVersion);
        } else {
            statements = operatorStatementRepository
                    .findBySettlementRunIdAndRunVersionOrderByStatementNo(settlementRunId, targetVersion);
        }

        Map<Integer, Organization> organizations = organizationRepository
                .findAllById(statements.stream().map(OperatorStatement::getOrganizationId).toList()).stream()
                .collect(Collectors.toMap(Organization::getOrganizationId, Function.identity()));

        Map<Integer, StatementRevenueBreakdown> revenue = statementRevenueReader.ofRunVersion(settlementRunId, targetVersion);
        return statements.stream()
                .map(statement -> settlementRunMapper.toStatement(statement, organizations.get(statement.getOrganizationId()),
                        deadlineOf(run, statement), StatementRevenueReader.breakdownOf(revenue, statement.getOrganizationId())))
                .toList();
    }

    // The confirm deadline of a statement of the run's current version (QT §13.2; UNI-73 B10).
    private OffsetDateTime deadlineOf(SettlementRun run, OperatorStatement statement) {
        return StatementDeadlineCalculator.deadlineOfStatement(run.getCalculatedAt(), run.getRunVersion(),
                statement.getRunVersion(), clearingProperties.autoConfirmDays());
    }

    // One DRAFT statement per party in the run's version, numbered <RunNo>-<code>-V<version> (UP-CLR-23, 25; 08 §4.10).
    private Map<Integer, UUID> writeStatements(SettlementRun run, List<StatementFigures> figures, UUID caller) {
        List<OperatorStatement> statements = figures.stream().<OperatorStatement>map(figure -> OperatorStatement.builder()
                        .operatorStatementId(UUID.randomUUID())
                        .settlementRunId(run.getSettlementRunId())
                        .runVersion(run.getRunVersion())
                        .organizationId(figure.party().organizationId())
                        .statementNo(SettlementNumbers.statementNo(run.getRunNo(), figure.party().organizationCode(), run.getRunVersion()))
                        .grossRevenueVnd(figure.grossRevenueVnd())
                        .subsidyRevenueVnd(figure.subsidyRevenueVnd())
                        .cashCollectedVnd(figure.cashCollectedVnd())
                        .deductionVnd(figure.deductionVnd())
                        .netPayableVnd(figure.netPayableVnd())
                        .status(OperatorStatementStatus.DRAFT)
                        .createdBy(caller)
                        .updatedBy(caller)
                        .build())
                .toList();
        operatorStatementRepository.saveAllAndFlush(statements);
        return statements.stream().collect(Collectors.toMap(OperatorStatement::getOrganizationId, OperatorStatement::getOperatorStatementId));
    }

    // CR lines, passenger-paid or state-paid, each already on its organization's statement of the same version (08 §4.9; V20 trigger).
    private void writeLines(SettlementRun run, List<LineDraft> drafts, Map<Integer, UUID> statementIds) {
        List<SettlementLine> lines = drafts.stream().map(draft -> SettlementLine.builder()
                        .settlementRunId(run.getSettlementRunId())
                        .runVersion(run.getRunVersion())
                        .operatorStatementId(statementIds.get(draft.organizationId()))
                        .organizationId(draft.organizationId())
                        .routeId(draft.routeId())
                        .revenueClass(draft.revenueClass())
                        .fundingSource(draft.fundingSource())
                        .direction(SettlementDirection.CR)
                        .amountVnd(draft.amountVnd())
                        .sourcePassAllocationId(draft.sourcePassAllocationId())
                        .sourceFreeCalcId(draft.sourceFreeCalcId())
                        .sourceRing1CalcId(draft.sourceRing1CalcId())
                        .sourceRideBusinessDate(draft.sourceRideBusinessDate())
                        .build())
                .toList();
        settlementLineRepository.saveAllAndFlush(lines);
    }

    // The run with the statements (with organization code and name) and lines of its current version (Q11 (b)).
    // The organization of the caller when the caller is an operator (OWN_ORGANIZATION scope), otherwise null (UP-IAM-11, UNI-73 B26).
    private Integer operatorScopeOrganizationId() {
        Integer callerOrg = currentUserService.currentOrganizationId();
        if (callerOrg == null) {
            return null;
        }
        Organization org = organizationRepository.findById(callerOrg).orElse(null);
        return (org != null && Boolean.TRUE.equals(org.getIsSettlementParty())) ? callerOrg : null;
    }

    // The run header with the statements and lines of one organization only (UNI-73 B25).
    private SettlementRunDetailResponse detailOfOrganization(SettlementRun run, Integer organizationId) {
        List<OperatorStatement> statements = operatorStatementRepository
                .findBySettlementRunIdAndOrganizationIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), organizationId,
                        run.getRunVersion());
        Map<Integer, Organization> organizations = organizationRepository
                .findAllById(statements.stream().map(OperatorStatement::getOrganizationId).toList()).stream()
                .collect(Collectors.toMap(Organization::getOrganizationId, Function.identity()));
        List<SettlementLine> lines = settlementLineRepository
                .findBySettlementRunIdAndRunVersionAndOrganizationIdOrderBySettlementLineId(run.getSettlementRunId(),
                        run.getRunVersion(), organizationId);
        Map<Integer, StatementRevenueBreakdown> revenue = statementRevenueReader.ofRunVersion(run.getSettlementRunId(), run.getRunVersion());
        return SettlementRunDetailResponse.builder()
                .run(settlementRunMapper.toHeader(run))
                .statements(statements.stream()
                        .map(statement -> settlementRunMapper.toStatement(statement, organizations.get(statement.getOrganizationId()),
                                deadlineOf(run, statement), StatementRevenueReader.breakdownOf(revenue, statement.getOrganizationId())))
                        .toList())
                .lines(settlementLineEnricher.enrich(lines, organizations))
                .voidable(isVoidable(run))
                .build();
    }

    // The run can be voided by the caller: the switch is on, the caller holds SETTLEMENT:VOID and the run is not void yet (UNI-88 Q9).
    private boolean isVoidable(SettlementRun run) {
        return Boolean.TRUE.equals(clearingProperties.voidEnabled())
                && run.getStatus() != SettlementRunStatus.VOID
                && currentUserService.hasPermission(VOID_PERMISSION);
    }

    private SettlementRunDetailResponse detailOf(SettlementRun run) {
        List<OperatorStatement> statements = operatorStatementRepository
                .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
        Map<Integer, Organization> organizations = organizationRepository
                .findAllById(statements.stream().map(OperatorStatement::getOrganizationId).toList()).stream()
                .collect(Collectors.toMap(Organization::getOrganizationId, Function.identity()));
        List<SettlementLine> lines = settlementLineRepository
                .findBySettlementRunIdAndRunVersionOrderBySettlementLineId(run.getSettlementRunId(), run.getRunVersion());
        Map<Integer, StatementRevenueBreakdown> revenue = statementRevenueReader.ofRunVersion(run.getSettlementRunId(), run.getRunVersion());
        return SettlementRunDetailResponse.builder()
                .run(settlementRunMapper.toSummary(run))
                .statements(statements.stream()
                        .map(statement -> settlementRunMapper.toStatement(statement, organizations.get(statement.getOrganizationId()),
                                deadlineOf(run, statement), StatementRevenueReader.breakdownOf(revenue, statement.getOrganizationId())))
                        .toList())
                .lines(settlementLineEnricher.enrich(lines, organizations))
                .voidable(isVoidable(run))
                .build();
    }

    // Submits a CALCULATED run for approval (CALCULATED -> PENDING_APPROVAL). Source: UP-CLR-14, 26; Spec §1.1.
    @Override
    @Transactional
    public SettlementRunDetailResponse submitRun(UUID settlementRunId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.submitRun] User {} submits run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findForUpdate(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));

        SettlementRunGuards.requireNotVoid(run);
        if (!run.getCalculatedBy().equals(caller)) {
            log.warn("[SettlementRunService.submitRun] User {} is not maker of {}", caller, run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_MAKER);
        }
        if (run.getStatus() != SettlementRunStatus.CALCULATED) {
            log.warn("[SettlementRunService.submitRun] Run {} is {}, not CALCULATED", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_CALCULATED);
        }

        List<OperatorStatement> statements = operatorStatementRepository
                .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
        if (statements.isEmpty() || statements.stream().anyMatch(s -> s.getStatus() != OperatorStatementStatus.CONFIRMED
                && s.getStatus() != OperatorStatementStatus.AUTO_CONFIRMED)) {
            log.warn("[SettlementRunService.submitRun] Run {} has unconfirmed statements", run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_STATEMENTS_NOT_CONFIRMED);
        }

        String currentHash = recomputeInputDataHash(run);
        if (!currentHash.equals(run.getInputDataHash())) {
            log.warn("[SettlementRunService.submitRun] Run {} hash mismatch (expected {}, got {})",
                    run.getRunNo(), run.getInputDataHash(), currentHash);
            throw new AppException(ErrorCode.SETTLEMENT_INPUT_DATA_CHANGED);
        }

        run.setStatus(SettlementRunStatus.PENDING_APPROVAL);
        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);

        settlementNotifier.submitted(run);
        log.info("[SettlementRunService.submitRun] Run {} submitted for approval", run.getRunNo());
        systemLogService.log(SERVICE, "submitRun", "INFO", "Settlement run submitted: " + run.getRunNo());
        return detailOf(run);
    }

    // Approves a run awaiting approval (PENDING_APPROVAL -> LEVEL_1_APPROVED, or LEVEL_1_APPROVED -> APPROVED).
    // Source: UP-CLR-06, 07, 15, 16, 27, 28; Spec §1.3.
    @Override
    @Transactional
    public SettlementRunDetailResponse approveRun(UUID settlementRunId, ApproveSettlementRunRequest request) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.approveRun] User {} approves run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));

        SettlementRunGuards.requireNotVoid(run);

        // 1. Maker check first (kiểm người lập không tự duyệt trước kiểm vai trò - Q4, UP-CLR-07)
        if (run.getCalculatedBy().equals(caller)) {
            log.warn("[SettlementRunService.approveRun] Maker {} cannot approve run {}", caller, run.getRunNo());
            throw new AppException(ErrorCode.MAKER_CANNOT_APPROVE);
        }

        // 2. Status check
        if (run.getStatus() != SettlementRunStatus.PENDING_APPROVAL && run.getStatus() != SettlementRunStatus.LEVEL_1_APPROVED) {
            log.warn("[SettlementRunService.approveRun] Run {} is {}, not awaiting approval", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL);
        }

        // 3. Hash check: if mismatch while awaiting approval, auto-reject in new transaction and throw 409
        String currentHash = recomputeInputDataHash(run);
        if (!currentHash.equals(run.getInputDataHash())) {
            log.warn("[SettlementRunService.approveRun] Hash mismatch for run {}. Auto-rejecting.", run.getRunNo());
            settlementRunRejectHelper.rejectDueToDataChanged(run.getSettlementRunId(), "dữ liệu đầu vào đã đổi");
            throw new AppException(ErrorCode.SETTLEMENT_INPUT_DATA_CHANGED);
        }

        // 4. Duplicate approver check (UP-CLR-15)
        if (settlementApprovalRepository.existsBySettlementRunIdAndRunVersionAndDecidedBy(
                run.getSettlementRunId(), run.getRunVersion(), caller)) {
            log.warn("[SettlementRunService.approveRun] Approver {} already decided in version {}", caller, run.getRunVersion());
            throw new AppException(ErrorCode.APPROVER_ALREADY_DECIDED);
        }

        // 5. Policy match check (UP-CLR-28, UP-IAM-10)
        short currentStep = SettlementApprovalCalculator.requiredStepForStatus(run.getStatus());
        List<ApprovalPolicy> allPolicies = approvalPolicyRepository
                .findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc("SETTLEMENT_DUAL_CONTROL");
        List<ApprovalPolicy> applicablePolicies = SettlementApprovalCalculator.applicablePolicies(allPolicies, run.getTotalSubsidyVnd());
        List<ApprovalPolicy> stepPolicies = SettlementApprovalCalculator.policiesForStep(applicablePolicies, currentStep);

        Staff staff = staffRepository.findById(caller)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        Organization org = organizationRepository.findById(staff.getOrganizationId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        String callerOrgType = org.getOrganizationType();

        List<UserRole> userRoles = userRoleRepository.findWithRoleAndPermissions(caller);
        Instant nowInstant = clock.instant();
        Set<String> callerRoleCodes = userRoles.stream()
                .filter(ur -> RoleGrantValidity.isEffective(ur.getValidFrom().toInstant(),
                        ur.getValidTo() != null ? ur.getValidTo().toInstant() : null, nowInstant))
                .map(ur -> ur.getRole().getRoleCode())
                .collect(Collectors.toSet());

        ApprovalPolicy matchedPolicy = SettlementApprovalCalculator.matchPolicy(stepPolicies, callerRoleCodes, callerOrgType)
                .orElseThrow(() -> {
                    log.warn("[SettlementRunService.approveRun] Caller {} does not match policies for step {}", caller, currentStep);
                    return new AppException(ErrorCode.APPROVAL_POLICY_NOT_MATCHED);
                });

        // 6. Policy already approved check (UP-CLR-28)
        if (settlementApprovalRepository.existsBySettlementRunIdAndRunVersionAndApprovalPolicyIdAndDecision(
                run.getSettlementRunId(), run.getRunVersion(), matchedPolicy.getApprovalPolicyId(), ApprovalDecision.APPROVED)) {
            log.warn("[SettlementRunService.approveRun] Policy {} already approved in version {}",
                    matchedPolicy.getApprovalPolicyId(), run.getRunVersion());
            throw new AppException(ErrorCode.POLICY_ALREADY_APPROVED);
        }

        // 7. Save SettlementApproval
        String comment = (request != null && request.getComment() != null) ? request.getComment().trim() : null;
        SettlementApproval approval = SettlementApproval.builder()
                .settlementRunId(run.getSettlementRunId())
                .approvalPolicyId(matchedPolicy.getApprovalPolicyId())
                .stepNo(matchedPolicy.getStepNo())
                .runVersion(run.getRunVersion())
                .decision(ApprovalDecision.APPROVED)
                .decidedBy(caller)
                .decidedAt(OffsetDateTime.now(clock))
                .comment(comment)
                .build();
        settlementApprovalRepository.saveAndFlush(approval);
        attachPendingEvidence(run, caller, approval);

        // 8. Check step completion & transitions (UP-CLR-27)
        List<SettlementApproval> versionApprovals = settlementApprovalRepository
                .findBySettlementRunIdAndRunVersionOrderByStepNoAscDecidedAtAsc(run.getSettlementRunId(), run.getRunVersion());

        if (currentStep == 1 && SettlementApprovalCalculator.isStepFullyApproved((short) 1, applicablePolicies, versionApprovals)) {
            run.setStatus(SettlementRunStatus.LEVEL_1_APPROVED);
            log.info("[SettlementRunService.approveRun] Run {} transitioned to LEVEL_1_APPROVED", run.getRunNo());
        } else if (currentStep == 2 && SettlementApprovalCalculator.isStepFullyApproved((short) 2, applicablePolicies, versionApprovals)) {
            run.setStatus(SettlementRunStatus.APPROVED);
            log.info("[SettlementRunService.approveRun] Run {} transitioned to APPROVED", run.getRunNo());
            // Statements move to FINAL when run is APPROVED (srs-08 §3.3)
            List<OperatorStatement> statements = operatorStatementRepository
                    .findBySettlementRunIdAndRunVersionOrderByStatementNo(run.getSettlementRunId(), run.getRunVersion());
            for (OperatorStatement st : statements) {
                if (st.getStatus() == OperatorStatementStatus.CONFIRMED || st.getStatus() == OperatorStatementStatus.AUTO_CONFIRMED) {
                    st.setStatus(OperatorStatementStatus.FINAL);
                    st.setUpdatedBy(caller);
                }
            }
            operatorStatementRepository.saveAllAndFlush(statements);
        }

        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);

        // Tells every other party who signed and where the run stands (UNI-81; the user: every approval step is notified).
        SettlementNotifier.ApprovalOutcome outcome = run.getStatus() == SettlementRunStatus.APPROVED
                ? SettlementNotifier.ApprovalOutcome.FINAL
                : currentStep == 1 && run.getStatus() == SettlementRunStatus.LEVEL_1_APPROVED
                        ? SettlementNotifier.ApprovalOutcome.LEVEL_ONE_DONE : SettlementNotifier.ApprovalOutcome.STEP_PARTIAL;
        settlementNotifier.approvalSigned(run, caller, staff.getFullName(), org.getOrganizationName(), currentStep, comment, outcome);

        systemLogService.log(SERVICE, "approveRun", "INFO",
                "Settlement run " + run.getRunNo() + " approved (step " + currentStep + ", status now " + run.getStatus() + ")");
        return detailOf(run);
    }

    // Rejects a run awaiting approval (moves run to REJECTED, reason mandatory). Source: UP-CLR-22; Spec §1.4.
    @Override
    @Transactional
    public SettlementRunDetailResponse rejectRun(UUID settlementRunId, RejectSettlementRunRequest request) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.rejectRun] User {} rejects run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));

        SettlementRunGuards.requireNotVoid(run);

        // 1. Maker check first (kiểm người lập không tự duyệt trước kiểm vai trò - Q4, UP-CLR-07)
        if (run.getCalculatedBy().equals(caller)) {
            log.warn("[SettlementRunService.rejectRun] Maker {} cannot reject run {}", caller, run.getRunNo());
            throw new AppException(ErrorCode.MAKER_CANNOT_APPROVE);
        }

        // 2. Status check
        if (run.getStatus() != SettlementRunStatus.PENDING_APPROVAL && run.getStatus() != SettlementRunStatus.LEVEL_1_APPROVED) {
            log.warn("[SettlementRunService.rejectRun] Run {} is {}, not awaiting approval", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL);
        }

        // 3. Reason check
        if (request == null || request.getComment() == null || request.getComment().trim().isEmpty() || request.getComment().length() > 500) {
            log.warn("[SettlementRunService.rejectRun] Missing or invalid rejection reason");
            throw new AppException(ErrorCode.APPROVAL_REJECT_REASON_REQUIRED);
        }

        // 4. Hash check: if mismatch, auto-reject in new transaction and throw 409
        String currentHash = recomputeInputDataHash(run);
        if (!currentHash.equals(run.getInputDataHash())) {
            log.warn("[SettlementRunService.rejectRun] Hash mismatch for run {}. Auto-rejecting.", run.getRunNo());
            settlementRunRejectHelper.rejectDueToDataChanged(run.getSettlementRunId(), "dữ liệu đầu vào đã đổi");
            throw new AppException(ErrorCode.SETTLEMENT_INPUT_DATA_CHANGED);
        }

        // 4b. A rejection needs at least one file (QT §7 bước 6, 7; UNI-73 B14)
        List<StatementEvidence> pendingFiles = statementEvidenceRepository
                .findBySettlementRunIdAndRunVersionAndUploadedByAndSettlementApprovalIdIsNullOrderByStatementEvidenceIdAsc(
                        run.getSettlementRunId(), run.getRunVersion(), caller);
        if (pendingFiles.isEmpty()) {
            log.warn("[SettlementRunService.rejectRun] Rejection of run {} without evidence", run.getRunNo());
            throw new AppException(ErrorCode.APPROVAL_REJECT_EVIDENCE_REQUIRED);
        }

        // 5. Duplicate approver check
        if (settlementApprovalRepository.existsBySettlementRunIdAndRunVersionAndDecidedBy(
                run.getSettlementRunId(), run.getRunVersion(), caller)) {
            log.warn("[SettlementRunService.rejectRun] Approver {} already decided in version {}", caller, run.getRunVersion());
            throw new AppException(ErrorCode.APPROVER_ALREADY_DECIDED);
        }

        // 6. Policy match check
        short currentStep = SettlementApprovalCalculator.requiredStepForStatus(run.getStatus());
        List<ApprovalPolicy> allPolicies = approvalPolicyRepository
                .findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc("SETTLEMENT_DUAL_CONTROL");
        List<ApprovalPolicy> applicablePolicies = SettlementApprovalCalculator.applicablePolicies(allPolicies, run.getTotalSubsidyVnd());
        List<ApprovalPolicy> stepPolicies = SettlementApprovalCalculator.policiesForStep(applicablePolicies, currentStep);

        Staff staff = staffRepository.findById(caller)
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        Organization org = organizationRepository.findById(staff.getOrganizationId())
                .orElseThrow(() -> new AppException(ErrorCode.UNAUTHORIZED));
        String callerOrgType = org.getOrganizationType();

        List<UserRole> userRoles = userRoleRepository.findWithRoleAndPermissions(caller);
        Instant nowInstant = clock.instant();
        Set<String> callerRoleCodes = userRoles.stream()
                .filter(ur -> RoleGrantValidity.isEffective(ur.getValidFrom().toInstant(),
                        ur.getValidTo() != null ? ur.getValidTo().toInstant() : null, nowInstant))
                .map(ur -> ur.getRole().getRoleCode())
                .collect(Collectors.toSet());

        ApprovalPolicy matchedPolicy = SettlementApprovalCalculator.matchPolicy(stepPolicies, callerRoleCodes, callerOrgType)
                .orElseThrow(() -> {
                    log.warn("[SettlementRunService.rejectRun] Caller {} does not match policies for step {}", caller, currentStep);
                    return new AppException(ErrorCode.APPROVAL_POLICY_NOT_MATCHED);
                });

        String reason = request.getComment().trim();
        SettlementApproval approval = SettlementApproval.builder()
                .settlementRunId(run.getSettlementRunId())
                .approvalPolicyId(matchedPolicy.getApprovalPolicyId())
                .stepNo(matchedPolicy.getStepNo())
                .runVersion(run.getRunVersion())
                .decision(ApprovalDecision.REJECTED)
                .decidedBy(caller)
                .decidedAt(OffsetDateTime.now(clock))
                .comment(reason)
                .build();
        settlementApprovalRepository.saveAndFlush(approval);
        attachEvidence(pendingFiles, approval);

        run.setStatus(SettlementRunStatus.REJECTED);
        run.setNotes(reason);
        run.setUpdatedBy(caller);
        settlementRunRepository.saveAndFlush(run);

        settlementNotifier.rejected(run, caller, "bởi " + staff.getFullName() + " (" + org.getOrganizationName() + ", cấp "
                + matchedPolicy.getStepNo() + ")", reason);
        log.info("[SettlementRunService.rejectRun] Run {} rejected: {}", run.getRunNo(), reason);
        systemLogService.log(SERVICE, "rejectRun", "INFO",
                "Settlement run " + run.getRunNo() + " rejected by " + caller + ": " + reason);
        return detailOf(run);
    }

    // Lists approval history records for a run. Source: UNI-68; Spec §1.5 B26.
    @Override
    @Transactional(readOnly = true)
    public List<SettlementApprovalResponse> listApprovals(UUID settlementRunId) {
        log.info("[SettlementRunService.listApprovals] Reading approval history for run {}", settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));

        List<SettlementApproval> approvals = settlementApprovalRepository
                .findBySettlementRunIdOrderByRunVersionDescStepNoAscDecidedAtAsc(run.getSettlementRunId());
        Map<Long, List<StatementEvidenceResponse>> filesByApproval = approvals.isEmpty() ? Map.of()
                : statementEvidenceRepository.findBySettlementApprovalIdInOrderByStatementEvidenceIdAsc(
                                approvals.stream().map(SettlementApproval::getSettlementApprovalId).toList()).stream()
                        .collect(Collectors.groupingBy(StatementEvidence::getSettlementApprovalId,
                                Collectors.mapping(settlementRunMapper::toEvidence, Collectors.toList())));
        // The role each decision satisfied, so the screen can tell which authority of step 2 has decided (UNI-99-ui §1K).
        Map<Short, String> roleByPolicy = approvalPolicyRepository.findAllById(
                        approvals.stream().map(SettlementApproval::getApprovalPolicyId).filter(Objects::nonNull).distinct().toList()).stream()
                .collect(Collectors.toMap(ApprovalPolicy::getApprovalPolicyId, ApprovalPolicy::getRequiredRoleCode));
        return approvals.stream().map(approval -> {
            SettlementApprovalResponse response = settlementRunMapper.toApproval(approval);
            response.setEvidenceFiles(filesByApproval.getOrDefault(approval.getSettlementApprovalId(), List.of()));
            response.setRequiredRoleCode(roleByPolicy.get(approval.getApprovalPolicyId()));
            return response;
        }).toList();
    }

    // Links the files the approver uploaded before deciding to the decision row (UNI-73 Q4; V26 trigger: set once).
    private void attachPendingEvidence(SettlementRun run, UUID caller, SettlementApproval approval) {
        attachEvidence(statementEvidenceRepository
                .findBySettlementRunIdAndRunVersionAndUploadedByAndSettlementApprovalIdIsNullOrderByStatementEvidenceIdAsc(
                        run.getSettlementRunId(), run.getRunVersion(), caller), approval);
    }

    // Sets the decision on each waiting file once; the V26 trigger refuses a second link (UNI-73 B16).
    private void attachEvidence(List<StatementEvidence> files, SettlementApproval approval) {
        if (files.isEmpty()) {
            return;
        }
        files.forEach(file -> file.setSettlementApprovalId(approval.getSettlementApprovalId()));
        statementEvidenceRepository.saveAllAndFlush(files);
    }

    // Stores a file the approver attaches to the coming decision. Allowed while the run awaits approval, not for the maker
    // (UP-CLR-07, UP-CLR-29; QT §7 bước 6, 7; UNI-73 B14, B15).
    @Override
    @Transactional
    public StatementEvidenceResponse uploadDecisionEvidence(UUID settlementRunId, MultipartFile file) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.uploadDecisionEvidence] User {} uploads a file for run {}", caller, settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        SettlementRunGuards.requireNotVoid(run);
        if (run.getCalculatedBy().equals(caller)) {
            log.warn("[SettlementRunService.uploadDecisionEvidence] Maker {} cannot attach decision files", caller);
            throw new AppException(ErrorCode.MAKER_CANNOT_APPROVE);
        }
        if (run.getStatus() != SettlementRunStatus.PENDING_APPROVAL && run.getStatus() != SettlementRunStatus.LEVEL_1_APPROVED) {
            log.warn("[SettlementRunService.uploadDecisionEvidence] Run {} is {}", run.getRunNo(), run.getStatus());
            throw new AppException(ErrorCode.SETTLEMENT_RUN_NOT_AWAITING_APPROVAL);
        }
        long waiting = statementEvidenceRepository.countBySettlementRunIdAndRunVersionAndUploadedByAndSettlementApprovalIdIsNull(
                run.getSettlementRunId(), run.getRunVersion(), caller);
        EvidenceFileStore.StoredFile stored = evidenceFileStore.validateAndStore(file, waiting,
                "evidence/runs/" + run.getSettlementRunId() + "/");

        OffsetDateTime now = OffsetDateTime.now(clock);
        StatementEvidence evidence = statementEvidenceRepository.saveAndFlush(StatementEvidence.builder()
                .settlementRunId(run.getSettlementRunId())
                .runVersion(run.getRunVersion())
                .fileName(stored.fileName())
                .contentType(stored.contentType())
                .sizeBytes(stored.sizeBytes())
                .storageKey(stored.storageKey())
                .sha256(stored.sha256())
                .uploadedBy(caller)
                .uploadedAt(now)
                .createdAt(now)
                .build());
        log.info("[SettlementRunService.uploadDecisionEvidence] Stored evidence {} for run {}", evidence.getStatementEvidenceId(), run.getRunNo());
        systemLogService.log(SERVICE, "uploadDecisionEvidence", "INFO",
                "Decision file " + evidence.getFileName() + " attached to run " + run.getRunNo());
        return settlementRunMapper.toEvidence(evidence);
    }

    // Deletes a file that still waits for its decision, only by the person who uploaded it (UP-CLR-29; UNI-73 B16).
    @Override
    @Transactional
    public void deleteDecisionEvidence(UUID settlementRunId, Long evidenceId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.deleteDecisionEvidence] User {} deletes file {} of run {}", caller, evidenceId, settlementRunId);
        SettlementRunGuards.requireNotVoid(settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND)));
        StatementEvidence evidence = statementEvidenceRepository
                .findBySettlementRunIdAndStatementEvidenceId(settlementRunId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
        if (!evidence.getUploadedBy().equals(caller)) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        if (evidence.getSettlementApprovalId() != null) {
            log.warn("[SettlementRunService.deleteDecisionEvidence] File {} already belongs to a decision", evidenceId);
            throw new AppException(ErrorCode.EVIDENCE_LOCKED_AFTER_DISPUTE);
        }
        statementEvidenceRepository.delete(evidence);
        statementEvidenceRepository.flush();
        evidenceStorage.delete(evidence.getStorageKey());
        systemLogService.log(SERVICE, "deleteDecisionEvidence", "INFO", "Decision file " + evidence.getFileName() + " deleted");
    }

    // Streams a file of a decision. A file that still waits for its decision is visible to its uploader only (UNI-73 B16).
    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadDecisionEvidence(UUID settlementRunId, Long evidenceId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.downloadDecisionEvidence] User {} downloads file {} of run {}", caller, evidenceId, settlementRunId);
        StatementEvidence evidence = findVisibleDecisionEvidence(settlementRunId, evidenceId, caller);
        return new DownloadedEvidence(evidenceStorage.loadAsResource(evidence.getStorageKey()), evidence.getFileName(),
                evidence.getContentType(), evidence.getSizeBytes());
    }

    // Gives a signed URL after the same visibility check as the download (UP-CLR-29; UNI-73 B16; UNI-86 Q12).
    @Override
    @Transactional(readOnly = true)
    public EvidenceUrlResponse decisionEvidenceUrl(UUID settlementRunId, Long evidenceId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[SettlementRunService.decisionEvidenceUrl] User {} signs file {} of run {}", caller, evidenceId, settlementRunId);
        StatementEvidence evidence = findVisibleDecisionEvidence(settlementRunId, evidenceId, caller);
        return evidenceStorage.createSignedUrl(evidence.getStorageKey());
    }

    // The file of a decision; one still waiting for its decision is visible to its uploader only (UNI-73 B16).
    private StatementEvidence findVisibleDecisionEvidence(UUID settlementRunId, Long evidenceId, UUID caller) {
        StatementEvidence evidence = statementEvidenceRepository
                .findBySettlementRunIdAndStatementEvidenceId(settlementRunId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));
        if (evidence.getSettlementApprovalId() == null && !evidence.getUploadedBy().equals(caller)) {
            throw new AppException(ErrorCode.EVIDENCE_NOT_FOUND);
        }
        return evidence;
    }

    // Compares two versions of a run: later minus earlier, by organization, route and revenue class. By default the current
    // version against the one before. An operator's accountant sees only their own organization (QT §13.1 mục 5; UNI-73 B18).
    @Override
    @Transactional(readOnly = true)
    public SettlementRunComparisonResponse compareVersions(UUID settlementRunId, Short fromVersion, Short toVersion) {
        log.info("[SettlementRunService.compareVersions] Comparing versions {} and {} of run {}", fromVersion, toVersion, settlementRunId);
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        short to = toVersion != null ? toVersion : run.getRunVersion();
        short from = fromVersion != null ? fromVersion : (short) (to - 1);
        if (from < 1 || to > run.getRunVersion() || from > to) {
            log.warn("[SettlementRunService.compareVersions] Versions {} and {} do not exist in run {}", from, to, run.getRunNo());
            throw new AppException(ErrorCode.SETTLEMENT_VERSION_NOT_FOUND);
        }

        Integer callerOrg = currentUserService.currentOrganizationId();
        boolean isOperator = false;
        if (callerOrg != null) {
            Organization org = organizationRepository.findById(callerOrg).orElse(null);
            isOperator = org != null && Boolean.TRUE.equals(org.getIsSettlementParty());
        }
        Integer onlyOrganization = isOperator ? callerOrg : null;

        List<SettlementVersionComparator.OrganizationDelta> deltas = SettlementVersionComparator.compare(
                versionLines(run.getSettlementRunId(), from, onlyOrganization),
                versionLines(run.getSettlementRunId(), to, onlyOrganization));
        Map<Integer, Organization> organizations = organizationRepository
                .findAllById(deltas.stream().map(SettlementVersionComparator.OrganizationDelta::organizationId).toList()).stream()
                .collect(Collectors.toMap(Organization::getOrganizationId, Function.identity()));

        // Route code and name of every route in the lines, loaded once (08 §4.1).
        Map<Integer, Route> routes = routeRepository.findAllById(deltas.stream()
                        .flatMap(delta -> delta.lines().stream())
                        .map(SettlementVersionComparator.LineDelta::routeId)
                        .filter(java.util.Objects::nonNull)
                        .distinct()
                        .toList()).stream()
                .collect(Collectors.toMap(Route::getRouteId, Function.identity()));

        List<SettlementRunComparisonResponse.OrganizationChange> changes = deltas.stream()
                .map(delta -> settlementRunMapper.toOrganizationChange(delta,
                        organizations.get(delta.organizationId()).getOrganizationCode(), routes))
                .toList();
        return settlementRunMapper.toComparison(run, from, to, changes);
    }

    // The lines of one version reduced for the comparison, optionally of one organization only.
    private List<SettlementVersionComparator.VersionLine> versionLines(UUID settlementRunId, short version, Integer onlyOrganization) {
        return settlementLineRepository.findBySettlementRunIdAndRunVersionOrderBySettlementLineId(settlementRunId, version).stream()
                .filter(line -> onlyOrganization == null || line.getOrganizationId().equals(onlyOrganization))
                .map(line -> new SettlementVersionComparator.VersionLine(line.getOrganizationId(), line.getRouteId(),
                        line.getRevenueClass(), line.getAmountVnd()))
                .toList();
    }

    // The run's lines and figures. A monthly run also takes the state-paid subsidy of its month from module Thu; a daily run has none
    // (UNI-99 Q11). Writes the subsidy calculation rows, so only the calculate and recalculate steps call it.
    private SettlementCalculation calculationOf(SettlementRun run, List<PassAllocationWindow> windows, List<SingleRideFare> fares,
            List<SettlementParty> parties) {
        List<SubsidyLine> subsidies = run.getPeriodType() == SettlementPeriodType.MONTHLY
                ? freeTicketSubsidy.subsidyForRun(run.getSettlementRunId(), run.getPeriodStart(), run.getPeriodEnd())
                : List.of();
        return SettlementCalculator.calculate(windows, fares, subsidies, parties);
    }

    // Recalculates current input data hash for comparison with run.inputDataHash (UP-CLR-21, 26).
    private String recomputeInputDataHash(SettlementRun run) {
        List<PassAllocationWindow> windows = passAllocation.windowsForRun(run.getSettlementRunId(), run.getPeriodStart(), run.getPeriodEnd());
        List<SingleRideFare> fares = rideQuery.singleRideFares(run.getPeriodStart(), run.getPeriodEnd());
        List<SettlementParty> parties = organizationRepository.findByIsSettlementPartyTrueOrderByOrganizationCode().stream()
                .map(organization -> new SettlementParty(organization.getOrganizationId(), organization.getOrganizationCode()))
                .toList();
        SettlementCalculation calculation = SettlementCalculator.calculate(windows, fares, parties);
        return SettlementCalculator.inputDataHash(calculation.acceptedAllocationIds(), calculation.rideIds());
    }
}
