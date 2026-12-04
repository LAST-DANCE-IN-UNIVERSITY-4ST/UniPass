package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.dto.response.fraud.FraudAlertResponse;
import vn.unipass.entity.FraudAlert;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.mapper.FraudAlertMapper;
import vn.unipass.repository.FraudAlertRepository;
import vn.unipass.service.AiLabelService;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.FraudAlertReviewService;
import vn.unipass.service.SystemLogService;
import vn.unipass.service.calculator.FraudAlertStatusCalculator;

/** Applies staff decisions to alerts and writes the training label. Source: .vibe/UNI-97/SPECS.md Q20 (a), Q21 (a), Q33 (a), Q41 (a). */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertReviewServiceImpl implements FraudAlertReviewService {

    FraudAlertRepository fraudAlertRepository;
    FraudAlertMapper fraudAlertMapper;
    AiLabelService aiLabelService;
    FraudAlertScope fraudAlertScope;
    CurrentUserService currentUserService;
    SystemLogService systemLogService;
    Clock clock;

    // One alert to a new status; ResolutionAction stays NONE and no card is blocked (srs-10b §1.5). Source: SPECS Q21 (a), Q41 (a).
    @Override
    @Transactional
    public FraudAlertResponse review(UUID alertId, String newStatus) {
        UUID reviewer = currentUserService.currentUserId();
        log.info("[FraudAlertReviewService.review] alert={} to={} by={}", alertId, newStatus, reviewer);
        FraudAlert alert = fraudAlertRepository.findById(alertId).orElseThrow(() -> new AppException(ErrorCode.FRAUD_ALERT_NOT_FOUND));
        fraudAlertScope.requireCanReview(alert, fraudAlertScope.viewer());
        FraudAlertResponse response = apply(alert, newStatus, reviewer);
        systemLogService.log("FraudAlertReviewService", "review", "INFO", "alert " + alertId + " now " + newStatus + " by " + reviewer);
        return response;
    }

    // Dismisses all the alerts or none: a missing one is 404, a final one is 422 and nothing changes. Source: SPECS Q20 (a).
    @Override
    @Transactional
    public List<FraudAlertResponse> dismissBatch(List<UUID> alertIds) {
        UUID reviewer = currentUserService.currentUserId();
        LinkedHashSet<UUID> ids = new LinkedHashSet<>(alertIds);
        log.info("[FraudAlertReviewService.dismissBatch] {} alerts by {}", ids.size(), reviewer);
        List<FraudAlert> alerts = fraudAlertRepository.findByFraudAlertIdIn(ids);
        if (alerts.size() != ids.size()) {
            throw new AppException(ErrorCode.FRAUD_ALERT_NOT_FOUND);
        }
        FraudAlertScope.Viewer viewer = fraudAlertScope.viewer();
        alerts.forEach(alert -> fraudAlertScope.requireCanReview(alert, viewer));
        List<FraudAlertResponse> responses = new ArrayList<>();
        for (FraudAlert alert : alerts) {
            responses.add(apply(alert, "DISMISSED", reviewer));
        }
        systemLogService.log("FraudAlertReviewService", "dismissBatch", "INFO", ids.size() + " alerts dismissed by " + reviewer);
        return responses;
    }

    // Checks the move, stamps the reviewer, saves, and records the label of a CONFIRMED or FALSE_POSITIVE decision.
    private FraudAlertResponse apply(FraudAlert alert, String newStatus, UUID reviewer) {
        if (!FraudAlertStatusCalculator.canMove(alert.getStatus(), newStatus)) {
            log.warn("[FraudAlertReviewService.apply] move {} to {} refused for alert {}", alert.getStatus(), newStatus, alert.getFraudAlertId());
            throw new AppException(ErrorCode.FRAUD_ALERT_STATUS_INVALID);
        }
        alert.setStatus(newStatus);
        alert.setReviewedBy(reviewer);
        alert.setReviewedAt(OffsetDateTime.now(clock));
        alert.setUpdatedBy(reviewer);
        if (FraudAlertStatusCalculator.isFinal(newStatus)) {
            alert.setResolutionAction("NONE");
        }
        FraudAlert saved = fraudAlertRepository.save(alert);
        if ("CONFIRMED".equals(newStatus)) {
            aiLabelService.recordAlertReview(saved, 1, reviewer);
        } else if ("FALSE_POSITIVE".equals(newStatus)) {
            aiLabelService.recordAlertReview(saved, 0, reviewer);
        }
        return fraudAlertMapper.toResponse(saved);
    }
}
