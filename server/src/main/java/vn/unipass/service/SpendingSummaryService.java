package vn.unipass.service;

import java.time.LocalDate;
import java.util.UUID;
import vn.unipass.dto.response.wallet.SpendingSummaryResponse;
import vn.unipass.enums.TransportMode;

/**
 * Spending statistics of the logged-in passenger's own wallet (UNI-89 C4, Q12 b). The one place that adds money for the
 * statistics screen, so the app never does.
 */
public interface SpendingSummaryService {

    /**
     * Totals, previous-period totals, a chart series and a per-route list for the days from..to (Vietnam business dates).
     * A mode or route filter leaves ticket purchases and refunds out (Q14). 404 WALLET_NOT_FOUND for an unknown account,
     * 403 UNAUTHORIZED when the caller is not its owner, 400 INVALID_KEY when from is after to or the period is over 366 days.
     */
    SpendingSummaryResponse summarize(UUID transitAccountId, LocalDate from, LocalDate to, TransportMode mode, Integer routeId);
}
