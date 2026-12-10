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
import vn.unipass.service.calculator.TopUpSuggestion;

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

    // Sends the in-app notice of a tap refused for a short balance. The suggested top-up is the shortfall rounded up to
    // the next 1,000 VND (9,765 → 10,000). The exact hold stays on the staff screen and is not written as the fare.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void insufficientBalance(UUID passengerId, String routeName, String boardStop, String tappedAt, Long balanceVnd,
            Long requiredAmountVnd) {
        log.info("[TapDenialNotifier.insufficientBalance] passenger={} route={} stop={}", passengerId, routeName, boardStop);
        if (passengerId == null) {
            return;
        }
        try {
            long balance = balanceVnd == null ? 0L : Math.max(0L, balanceVnd);
            long required = requiredAmountVnd == null ? 0L : Math.max(0L, requiredAmountVnd);
            long shortfall = required > balance ? required - balance : 0L;
            long topUp = TopUpSuggestion.coverShortfall(shortfall);
            String balanceLine = "";
            if (balanceVnd != null) {
                balanceLine = " Số dư hiện tại: " + NotificationRenderer.formatMoney(balance) + ".";
            }
            if (topUp > 0) {
                balanceLine = balanceLine + " Cần nạp thêm " + NotificationRenderer.formatMoney(topUp) + ".";
            }
            notificationPublisher.publish(NotificationEvent.forPassenger(NotificationTemplateCode.TAP_DENIED_INSUFFICIENT_BALANCE, passengerId,
                    Map.of("routeName", routeName, "boardStop", boardStop, "tappedAt", tappedAt, "balanceLine", balanceLine),
                    Map.of(), topUp > 0 ? Map.of("topUpVnd", topUp) : Map.of()));
        } catch (RuntimeException ex) {
            log.warn("[TapDenialNotifier.insufficientBalance] notification not saved: {}", ex.getMessage());
        }
    }
}
