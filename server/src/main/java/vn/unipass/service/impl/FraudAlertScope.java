package vn.unipass.service.impl;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import vn.unipass.entity.FraudAlert;
import vn.unipass.entity.Organization;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.OrganizationRepository;
import vn.unipass.service.CurrentUserService;
import vn.unipass.service.calculator.AlertScopeCalculator;

/** Reads who is looking at the alerts (organization and its type) and applies {@link AlertScopeCalculator}. Source: SPECS Q53, Q54, Q72 (a). */
@Slf4j
@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class FraudAlertScope {

    CurrentUserService currentUserService;
    OrganizationRepository organizationRepository;

    /** The caller's organization id and type; both null for an account that is not staff. */
    public record Viewer(Integer organizationId, String organizationType) {

        public boolean seesAll() {
            return AlertScopeCalculator.REGULATOR.equals(organizationType);
        }
    }

    // The organization of the logged-in staff account and its type. Source: SPECS Q54.
    public Viewer viewer() {
        Integer organizationId = currentUserService.currentOrganizationId();
        String type = organizationId == null ? null
                : organizationRepository.findById(organizationId).map(Organization::getOrganizationType).orElse(null);
        return new Viewer(organizationId, type);
    }

    // Throws 403 when the caller may not open or review the alert (another operator's, or one with no organization). Source: SPECS Q72 (a).
    public void requireCanReview(FraudAlert alert, Viewer viewer) {
        if (!AlertScopeCalculator.canReview(viewer.organizationType(), viewer.organizationId(), alert.getOrganizationId())) {
            log.warn("[FraudAlertScope.requireCanReview] alert {} of organization {} is outside the scope of organization {}",
                    alert.getFraudAlertId(), alert.getOrganizationId(), viewer.organizationId());
            throw new AppException(ErrorCode.FRAUD_ALERT_OUT_OF_SCOPE);
        }
    }

    // Same rule for reading one alert. Source: SPECS Q53, Q54.
    public void requireCanSee(FraudAlert alert, Viewer viewer) {
        if (!AlertScopeCalculator.canSee(viewer.organizationType(), viewer.organizationId(), alert.getOrganizationId())) {
            log.warn("[FraudAlertScope.requireCanSee] alert {} of organization {} is outside the scope of organization {}",
                    alert.getFraudAlertId(), alert.getOrganizationId(), viewer.organizationId());
            throw new AppException(ErrorCode.FRAUD_ALERT_OUT_OF_SCOPE);
        }
    }
}
