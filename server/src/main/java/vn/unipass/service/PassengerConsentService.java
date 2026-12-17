package vn.unipass.service;

import java.util.UUID;

/**
 * The privacy-policy consent a passenger gives before sending a CCCD or an entitlement application.
 * Source: docs/database/03-passenger-identity-entitlement.md §4.7; NĐ 13/2023/NĐ-CP; UNI-97.
 */
public interface PassengerConsentService {

    /** Refuses the request (400 POLICY_CONSENT_REQUIRED) unless the box was ticked and the policy version looks like 2026.1. */
    void requirePrivacyConsent(Boolean policyAccepted, String policyVersion);

    /** Writes the agreement (PRIVACY, version, time) to tblPassengerConsent and the business log, after the application was accepted. */
    void recordPrivacyConsent(UUID userAccountId, String policyVersion);
}
