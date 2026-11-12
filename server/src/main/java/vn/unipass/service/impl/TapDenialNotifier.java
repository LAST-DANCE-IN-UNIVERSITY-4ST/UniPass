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
import vn.unipass.enums.NotificationTemplateCode;
import vn.unipass.service.NotificationPublisher;
import vn.unipass.service.calculator.NotificationRenderer;

/**
 * Tells the wallet owner that a scan was refused for a short balance. It runs in its own transaction (REQUIRES_NEW) because
 * the refused tap-in rolls back, and the notification must survive that rollback. A failure here never hides the refusal.
 * Source: UNI-87; docs/database/09-dispute-notification-report.md §4.4; CLAUDE.md "Electronic bus" hold.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TapDenialNotifier {

    NotificationPublisher notificationPublisher;

    // Sends the in-app notice of a tap-in refused for a short balance; the balance is the figure the wallet showed at the scan.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void insufficientBalance(UUID passengerId, String routeName, String boardStop, String tappedAt, Long balanceVnd) {
        log.info("[TapDenialNotifier.insufficientBalance] passenger={} route={} stop={}", passengerId, routeName, boardStop);
        if (passengerId == null) {
            return;
        }
        try {
            notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TAP_DENIED_INSUFFICIENT_BALANCE, passengerId,
                    Map.of("routeName", routeName, "boardStop", boardStop, "tappedAt", tappedAt,
                            "balanceLine", balanceVnd != null ? " Số dư hiện tại: " + NotificationRenderer.formatMoney(balanceVnd) + "." : ""),
                    Map.of(), Map.of()));
        } catch (RuntimeException ex) {
            log.warn("[TapDenialNotifier.insufficientBalance] notification not saved: {}", ex.getMessage());
        }
    }
}
