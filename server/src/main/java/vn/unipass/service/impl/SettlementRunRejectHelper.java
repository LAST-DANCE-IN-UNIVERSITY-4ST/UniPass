package vn.unipass.service.impl;

import java.util.Map;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.domain.notification.NotificationEvent;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.SettlementRunRepository;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationFormats;
import vn.unipass.service.SettlementNotifier;
import vn.unipass.service.SystemLogService;

/**
 * Helper component executing settlement run rejection in an isolated transaction (Propagation.REQUIRES_NEW)
 * so that state updates are committed before throwing an exception to the client (Q1).
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-26, Q101.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SettlementRunRejectHelper {

    private static final String SERVICE = "SettlementRunService";
    private static final UUID SYSTEM_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");

    SettlementRunRepository settlementRunRepository;
    SystemLogService systemLogService;
    SettlementNotifier settlementNotifier;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void rejectDueToDataChanged(UUID settlementRunId, String reason) {
        SettlementRun run = settlementRunRepository.findById(settlementRunId)
                .orElseThrow(() -> new AppException(ErrorCode.SETTLEMENT_RUN_NOT_FOUND));
        run.setStatus(SettlementRunStatus.REJECTED);
        run.setNotes(reason);
        run.setUpdatedBy(SYSTEM_ID);
        settlementRunRepository.saveAndFlush(run);
        log.warn("[SettlementRunRejectHelper.rejectDueToDataChanged] Settlement run {} automatically REJECTED: {}",
                run.getRunNo(), reason);
        systemLogService.log(SERVICE, "rejectDueToDataChanged", "WARN",
                "Settlement run " + run.getRunNo() + " automatically REJECTED: " + reason);
        // Every party is told, the maker to recalculate, like after a rejection by an approver (UNI-81; srs-08 UP-CLR-26).
        settlementNotifier.rejected(run, null, "tự động bởi hệ thống", reason);
    }
}

