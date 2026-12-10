package vn.unipass.service;

import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.fraud.FraudAlertResponse;

/**
 * Staff decisions on fraud alerts. Changes only the alert's Status, ReviewedBy, ReviewedAt and ResolutionAction (NONE): no card is blocked
 * and no money row is touched (srs-10b §1.5, UP-AI-04). Source: .vibe/UNI-97/SPECS.md Q20 (a), Q21 (a), Q41 (a).
 */
public interface FraudAlertReviewService {

    /** Moves one alert to a new status if the move is allowed; CONFIRMED and FALSE_POSITIVE also make a training label. */
    FraudAlertResponse review(UUID alertId, String newStatus);

    /** Dismisses many alerts at once, all or none; DISMISSED makes no label. */
    List<FraudAlertResponse> dismissBatch(List<UUID> alertIds);
}
