package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.unipass.domain.ledger.LedgerBusinessDate;
import vn.unipass.service.NotificationDispatchService;

/**
 * Runs the EMAIL sender every NOTIFICATION_DISPATCH_INTERVAL and the retention purge once per business day.
 * Source: .vibe/UNI-81/SPECS.md B10, Q12; same shape as StatementAutoConfirmScheduler.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class NotificationDispatchScheduler {

    final NotificationDispatchService dispatchService;
    final Clock clock;
    LocalDate lastPurgeDate;

    // Sends due emails, then purges once on the first run of each business day; a failure waits for the next tick. Source: UNI-81 Q12, B10.
    @Scheduled(fixedDelayString = "${unipass.notification.dispatch-interval}",
            initialDelayString = "${unipass.notification.dispatch-interval}")
    public void run() {
        try {
            dispatchService.dispatchDue();
        } catch (RuntimeException e) {
            log.error("[NotificationDispatchScheduler.run] Dispatch failed; the next tick retries", e);
        }
        LocalDate today = LedgerBusinessDate.of(clock.instant());
        if (!today.equals(lastPurgeDate)) {
            try {
                dispatchService.purgeExpired();
                lastPurgeDate = today;
            } catch (RuntimeException e) {
                log.error("[NotificationDispatchScheduler.run] Purge failed; the next tick retries", e);
            }
        }
    }
}
