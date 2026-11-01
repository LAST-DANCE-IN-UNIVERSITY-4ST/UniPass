package vn.unipass.service.impl;

import java.io.IOException;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.unipass.config.EvidenceProperties;
import vn.unipass.dto.request.clearing.ConfirmStatementRequest;
import vn.unipass.dto.request.clearing.DisputeStatementRequest;
import vn.unipass.dto.response.clearing.DownloadedEvidence;
import vn.unipass.dto.response.clearing.OperatorStatementResponse;
import vn.unipass.dto.response.clearing.StatementDetailResponse;
import vn.unipass.dto.response.clearing.StatementEvidenceResponse;
import vn.unipass.dto.response.clearing.StatementRouteItemResponse;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.entity.Organization;
import vn.unipass.entity.SettlementRun;
import vn.unipass.entity.StatementEvidence;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.SettlementRunMapper;
import vn.unipass.repository.OperatorStatementRepository;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.repository.PassAllocationJdbcRepository;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.repository.StatementEvidenceRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.EvidenceStorage;
import vn.unipass.service.OperatorStatementService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.EvidenceValidator;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class OperatorStatementServiceImpl implements OperatorStatementService {

    OperatorStatementRepository operatorStatementRepository;
    StatementEvidenceRepository statementEvidenceRepository;
    SettlementRunRepository settlementRunRepository;
    OrganizationRepository organizationRepository;
    PassAllocationJdbcRepository passAllocationJdbcRepository;
    EvidenceStorage evidenceStorage;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    SettlementRunMapper settlementRunMapper;
    EvidenceProperties evidenceProperties;
    Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StatementDetailResponse getStatement(UUID operatorStatementId) {
        log.info("[OperatorStatementService.getStatement] Reading statement {}", operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationReadAccess(statement);

        Organization organization = organizationRepository.findById(statement.getOrganizationId()).orElse(null);
        OperatorStatementResponse statementResponse = settlementRunMapper.toStatement(statement, organization);

        List<StatementRouteItemResponse> routeItems = passAllocationJdbcRepository
                .findRouteBreakdownForRunAndOrganization(statement.getSettlementRunId(), statement.getOrganizationId());

        List<StatementEvidenceResponse> evidenceResponses = statementEvidenceRepository
                .findByOperatorStatementIdOrderByStatementEvidenceIdAsc(operatorStatementId).stream()
                .map(this::toEvidenceResponse)
                .toList();

        return StatementDetailResponse.builder()
                .statement(statementResponse)
                .routeItems(routeItems)
                .evidenceFiles(evidenceResponses)
                .build();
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

        log.info("[OperatorStatementService.confirmStatement] Statement {} confirmed", statement.getStatementNo());
        systemLogService.log("OperatorStatementService", "confirmStatement", "INFO", "Statement confirmed: " + statement.getStatementNo());
        return getStatement(operatorStatementId);
    }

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

        statement.setStatus(OperatorStatementStatus.DISPUTED);
        statement.setConfirmedBy(caller);
        statement.setConfirmedAt(OffsetDateTime.now(clock));
        statement.setConfirmComment(request.getComment().trim());
        statement.setUpdatedBy(caller);
        operatorStatementRepository.saveAndFlush(statement);

        log.info("[OperatorStatementService.disputeStatement] Statement {} disputed: {}", statement.getStatementNo(),
                statement.getConfirmComment());
        systemLogService.log("OperatorStatementService", "disputeStatement", "INFO",
                "Statement disputed: " + statement.getStatementNo() + ", reason: " + statement.getConfirmComment());
        return getStatement(operatorStatementId);
    }

    @Override
    @Transactional
    public StatementEvidenceResponse uploadEvidence(UUID operatorStatementId, MultipartFile file) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.uploadEvidence] User {} uploads evidence to statement {}", caller, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);

        if (statement.getStatus() != OperatorStatementStatus.DRAFT) {
            log.warn("[OperatorStatementService.uploadEvidence] Statement {} is {}, cannot upload evidence",
                    statement.getStatementNo(), statement.getStatus());
            throw new AppException(ErrorCode.STATEMENT_NOT_DRAFT);
        }

        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.EVIDENCE_FILE_EMPTY);
        }

        EvidenceValidator.validateContentType(file.getContentType(), file.getOriginalFilename());
        EvidenceValidator.validateSize(file.getSize(), evidenceProperties.maxFileSizeBytes());
        long currentCount = statementEvidenceRepository.countByOperatorStatementId(operatorStatementId);
        EvidenceValidator.validateCount(currentCount, evidenceProperties.maxFilesPerStatement());

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            log.error("[OperatorStatementService.uploadEvidence] Error reading file bytes", e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }
        String sha256 = EvidenceValidator.sha256(bytes);

        String ext = getFileExtension(file.getOriginalFilename());
        String storageKey = "evidence/" + operatorStatementId + "/" + UUID.randomUUID() + ext;

        try {
            evidenceStorage.store(storageKey, file.getInputStream(), file.getSize(), file.getContentType());
        } catch (IOException e) {
            log.error("[OperatorStatementService.uploadEvidence] Error storing file", e);
            throw new AppException(ErrorCode.UNCATEGORIZED_EXCEPTION);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        StatementEvidence evidence = StatementEvidence.builder()
                .operatorStatementId(operatorStatementId)
                .runVersion(statement.getRunVersion())
                .fileName(sanitizeFilename(file.getOriginalFilename()))
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .storageKey(storageKey)
                .sha256(sha256)
                .uploadedBy(caller)
                .uploadedAt(now)
                .createdAt(now)
                .build();
        evidence = statementEvidenceRepository.saveAndFlush(evidence);

        log.info("[OperatorStatementService.uploadEvidence] Evidence uploaded: id={}, file={}, sha256={}",
                evidence.getStatementEvidenceId(), evidence.getFileName(), evidence.getSha256());
        systemLogService.log("OperatorStatementService", "uploadEvidence", "INFO",
                "Uploaded evidence " + evidence.getFileName() + " to statement " + statement.getStatementNo());
        return toEvidenceResponse(evidence);
    }

    @Override
    @Transactional(readOnly = true)
    public DownloadedEvidence downloadEvidence(UUID operatorStatementId, Long evidenceId) {
        log.info("[OperatorStatementService.downloadEvidence] Downloading evidence {} for statement {}", evidenceId, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationReadAccess(statement);

        StatementEvidence evidence = statementEvidenceRepository
                .findByOperatorStatementIdAndStatementEvidenceId(operatorStatementId, evidenceId)
                .orElseThrow(() -> new AppException(ErrorCode.EVIDENCE_NOT_FOUND));

        Resource resource = evidenceStorage.loadAsResource(evidence.getStorageKey());
        return new DownloadedEvidence(resource, evidence.getFileName(), evidence.getContentType(), evidence.getSizeBytes());
    }

    @Override
    @Transactional
    public void deleteEvidence(UUID operatorStatementId, Long evidenceId) {
        UUID caller = currentUserService.currentUserId();
        log.info("[OperatorStatementService.deleteEvidence] User {} deletes evidence {} for statement {}", caller, evidenceId, operatorStatementId);
        OperatorStatement statement = findStatement(operatorStatementId);
        checkOrganizationWriteAccess(statement);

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

    private StatementEvidenceResponse toEvidenceResponse(StatementEvidence evidence) {
        return StatementEvidenceResponse.builder()
                .statementEvidenceId(evidence.getStatementEvidenceId())
                .operatorStatementId(evidence.getOperatorStatementId())
                .runVersion(evidence.getRunVersion())
                .fileName(evidence.getFileName())
                .contentType(evidence.getContentType())
                .sizeBytes(evidence.getSizeBytes())
                .sha256(evidence.getSha256())
                .uploadedBy(evidence.getUploadedBy())
                .uploadedAt(evidence.getUploadedAt())
                .build();
    }

    private String getFileExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf("."));
    }

    private String sanitizeFilename(String fileName) {
        if (fileName == null) {
            return "evidence";
        }
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
