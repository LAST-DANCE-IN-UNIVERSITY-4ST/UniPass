package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.experimental.NonFinal;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.unipass.service.TopUpPaymentService;

/**
 * Asks ZaloPay about open top-ups on a timer, so the wallet is credited when the rider paid and then closed the page, and
 * when no callback can reach this machine. The ZaloPay overview asks the merchant to query when no callback arrives.
 * Interval and batch size come from .env. Source: https://developer.zalopay.vn/v2/general/overview.html ; UNI-83.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TopUpReconciliationScheduler {

    TopUpPaymentService topUpPaymentService;

    @NonFinal
    @Value("${unipass.zalopay.reconcile-batch-size}")
    int batchSize;

    // One check per interval; a failure is logged and the next interval tries again. The first run waits one interval.
    @Scheduled(fixedDelayString = "PT${unipass.zalopay.reconcile-delay-seconds}S",
            initialDelayString = "PT${unipass.zalopay.reconcile-delay-seconds}S")
    public void run() {
        try {
            topUpPaymentService.reconcilePending(batchSize);
        } catch (RuntimeException e) {
            log.error("[TopUpReconciliationScheduler.run] Reconciliation failed; the next run retries", e);
        }
    }
}
