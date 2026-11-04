package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.unipass.service.OperatorStatementService;

/**
 * Looks for statements whose confirm window has closed and has the service auto-confirm them. The interval comes from
 * .env. Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §7 bước 3, §13.1 mục 1; .vibe/UNI-73/SPECS.md B4, Q3.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class StatementAutoConfirmScheduler {

    OperatorStatementService operatorStatementService;

    // Auto-confirms overdue statements once per interval; the first run waits one interval so startup stays quiet.
    @Scheduled(fixedDelayString = "${unipass.clearing.auto-confirm-scan-interval}",
            initialDelayString = "${unipass.clearing.auto-confirm-scan-interval}")
    public void run() {
        try {
            int confirmed = operatorStatementService.autoConfirmOverdueStatements();
            log.info("[StatementAutoConfirmScheduler.run] Auto-confirmed {} overdue statements", confirmed);
        } catch (RuntimeException e) {
            log.error("[StatementAutoConfirmScheduler.run] Auto-confirm scan failed; the next scan retries", e);
        }
    }
}
