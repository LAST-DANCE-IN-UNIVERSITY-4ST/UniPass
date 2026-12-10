package vn.unipass.service.impl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerConsent;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.repository.PassengerConsentRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.PassengerConsentService;
import vn.unipass.service.SystemLogService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class PassengerConsentServiceImpl implements PassengerConsentService {

    private static final String PRIVACY = "PRIVACY";
    // A version is a year and a number, like 2026.1; the column is varchar(10) (docs/database/03 §4.7).
    private static final Pattern VERSION = Pattern.compile("^\\d{4}\\.\\d{1,3}$");

    PassengerConsentRepository passengerConsentRepository;
    PassengerRepository passengerRepository;
    SystemLogService systemLogService;
    Clock clock;

    // Refuses a CCCD or entitlement upload sent without the policy box ticked. Source: UNI-97 Q81.
    @Override
    public void requirePrivacyConsent(Boolean policyAccepted, String policyVersion) {
        log.info("[PassengerConsentService.requirePrivacyConsent] accepted={}, version={}", policyAccepted, policyVersion);
        if (!Boolean.TRUE.equals(policyAccepted) || policyVersion == null || !VERSION.matcher(policyVersion.strip()).matches()) {
            log.warn("[PassengerConsentService.requirePrivacyConsent] consent missing or version invalid");
            throw new AppException(ErrorCode.POLICY_CONSENT_REQUIRED);
        }
    }

    // Records who agreed to which policy version and when. Source: docs/database/03 §4.7; UNI-97 Q81.
    @Override
    @Transactional
    public void recordPrivacyConsent(UUID userAccountId, String policyVersion) {
        log.info("[PassengerConsentService.recordPrivacyConsent] user={}, version={}", userAccountId, policyVersion);
        Passenger passenger = passengerRepository.findByUserAccountId(userAccountId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        passengerConsentRepository.save(PassengerConsent.builder()
                .passengerId(passenger.getPassengerId())
                .consentCode(PRIVACY)
                .consentVersion(policyVersion.strip())
                .grantedAt(OffsetDateTime.now(clock))
                .build());
        systemLogService.log("PassengerConsentService", "recordPrivacyConsent", "INFO",
                "passenger=" + passenger.getPassengerId() + " agreed PRIVACY version " + policyVersion.strip());
    }
}
