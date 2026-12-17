package vn.unipass.service.impl;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.EntitlementType;
import vn.unipass.entity.Passenger;
import vn.unipass.entity.PassengerEntitlement;
import vn.unipass.entity.UserAccount;
import vn.unipass.enums.PassengerVerificationLevel;
import vn.unipass.repository.EntitlementTypeRepository;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.SystemLogService;

/**
 * Daily DOB entitlement {@code FREE_ELDERLY} only after identity verification. Under-6 concessions are out of P0 scope.
 * Source: docs/database/03 §4.1 (Đăng ký ưu tiên/miễn phí → EKYC_ID/COUNTER_VERIFIED); §6.1; UP-PAX-03.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EntitlementDerivationServiceImpl {

    PassengerRepository passengerRepository;
    EntitlementTypeRepository entitlementTypeRepository;
    PassengerEntitlementRepository passengerEntitlementRepository;
    SystemLogService systemLogService;
    Clock clock;

    @Scheduled(cron = "${unipass.entitlement.derivation-cron:0 30 0 * * *}", zone = "Asia/Ho_Chi_Minh")
    @Transactional
    public void runDaily() {
        deriveFor(LocalDate.now(clock));
    }

    @Transactional
    public void deriveFor(LocalDate asOf) {
        log.info("[EntitlementDerivationService.deriveFor] asOf={}", asOf);
        EntitlementType elderly = entitlementTypeRepository.findByEntitlementCode("FREE_ELDERLY").orElse(null);
        EntitlementType child = entitlementTypeRepository.findByEntitlementCode("FREE_CHILD_UNDER6").orElse(null);
        if (elderly == null || child == null) {
            log.warn("[EntitlementDerivationService.deriveFor] Missing entitlement types, skip");
            return;
        }
        List<Passenger> passengers = passengerRepository.findAll();
        int grants = 0;
        for (Passenger passenger : passengers) {
            grants += deriveForPassenger(passenger, elderly, child, asOf);
        }
        systemLogService.log("EntitlementDerivationService", "deriveFor", "INFO", "grants=" + grants + " asOf=" + asOf);
    }

    /** Runs right after eKYC / counter verify so the profile wizard does not wait for the daily job. Source: 03 §6.1; UNI-90. */
    @Transactional
    public void deriveForPassengerId(UUID passengerId, LocalDate asOf) {
        EntitlementType elderly = entitlementTypeRepository.findByEntitlementCode("FREE_ELDERLY").orElse(null);
        EntitlementType child = entitlementTypeRepository.findByEntitlementCode("FREE_CHILD_UNDER6").orElse(null);
        if (elderly == null || child == null) {
            return;
        }
        passengerRepository.findById(passengerId).ifPresent(p -> deriveForPassenger(p, elderly, child, asOf));
    }

    private int deriveForPassenger(Passenger passenger, EntitlementType elderly, EntitlementType child, LocalDate asOf) {
        if (passenger.getDateOfBirth() == null || !identityVerifiedForConcession(passenger)) {
            return 0;
        }
        int grants = 0;
        int age = Period.between(passenger.getDateOfBirth(), asOf).getYears();
        if (age >= 60) {
            grants += grantIfMissing(passenger.getPassengerId(), elderly.getEntitlementTypeId(), asOf);
        }
        if (age < 6) {
            grants += grantIfMissing(passenger.getPassengerId(), child.getEntitlementTypeId(), asOf);
        } else {
            closeChild(passenger.getPassengerId(), child.getEntitlementTypeId(), asOf);
        }
        return grants;
    }

    /** Auto FREE_* from DOB only when CCCD/counter identity is verified (03 §4.1 action table). */
    private static boolean identityVerifiedForConcession(Passenger passenger) {
        PassengerVerificationLevel level = passenger.getVerificationLevel();
        return level == PassengerVerificationLevel.EKYC_ID
                || level == PassengerVerificationLevel.COUNTER_VERIFIED;
    }

    private void closeChild(UUID passengerId, short typeId, LocalDate asOf) {
        passengerEntitlementRepository.findByPassengerIdAndApprovalStatus(passengerId, "APPROVED").stream()
                .filter(pe -> pe.getEntitlementTypeId().equals(typeId) && pe.getValidTo() == null)
                .forEach(pe -> {
                    pe.setValidTo(asOf.minusDays(1));
                    pe.setUpdatedBy(UserAccount.SYSTEM_ACCOUNT_ID);
                    passengerEntitlementRepository.save(pe);
                });
    }

    private int grantIfMissing(UUID passengerId, short typeId, LocalDate asOf) {
        if (passengerEntitlementRepository.existsByPassengerIdAndEntitlementTypeIdAndApprovalStatus(
                passengerId, typeId, "PENDING")) {
            return 0;
        }
        List<PassengerEntitlement> active = passengerEntitlementRepository.findActiveByPassengerAndClass(passengerId, "FREE", asOf);
        boolean has = active.stream().anyMatch(pe -> pe.getEntitlementTypeId().equals(typeId));
        if (has) {
            return 0;
        }
        passengerEntitlementRepository.save(PassengerEntitlement.builder()
                .passengerId(passengerId)
                .entitlementTypeId(typeId)
                .approvalStatus("APPROVED")
                .validFrom(asOf)
                .sourceChannel("AUTO_DOB")
                .createdBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .updatedBy(UserAccount.SYSTEM_ACCOUNT_ID)
                .build());
        return 1;
    }

}
