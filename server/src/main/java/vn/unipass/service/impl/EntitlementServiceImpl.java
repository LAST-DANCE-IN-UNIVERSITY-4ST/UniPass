package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.repository.PassengerEntitlementRepository;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.service.EntitlementService;
import vn.unipass.service.SystemLogService;

/** Real Entitlement interface for module Thu. Source: docs/specs/architecture/03-giao-dien-module.md; UNI-25 Q3. */
@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class EntitlementServiceImpl implements EntitlementService {

    PassengerEntitlementRepository passengerEntitlementRepository;
    PassengerRepository passengerRepository;
    SystemLogService systemLogService;

    @Override
    @Transactional(readOnly = true)
    public boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate) {
        log.info("[EntitlementService.hasValidPriorityEntitlement] passenger {} on {}", passengerId, onDate);
        if (passengerId == null) {
            return false;
        }
        List<?> rows = passengerEntitlementRepository.findActiveByPassengerAndClass(passengerId, "PRIORITY", onDate);
        boolean entitled = !rows.isEmpty();
        log.info("[EntitlementService.hasValidPriorityEntitlement] result={}", entitled);
        systemLogService.log("EntitlementService", "hasValidPriorityEntitlement", "INFO",
                "passenger=" + passengerId + " entitled=" + entitled);
        return entitled;
    }

    // A FREE rider rides without a ticket; asked before a ticket order is placed (UNI-97, direction a).
    @Override
    @Transactional(readOnly = true)
    public boolean hasValidFreeEntitlement(UUID passengerId, LocalDate onDate) {
        log.info("[EntitlementService.hasValidFreeEntitlement] passenger {} on {}", passengerId, onDate);
        if (passengerId == null) {
            return false;
        }
        boolean entitled = !passengerEntitlementRepository.findActiveByPassengerAndClass(passengerId, "FREE", onDate).isEmpty();
        log.info("[EntitlementService.hasValidFreeEntitlement] result={}", entitled);
        systemLogService.log("EntitlementService", "hasValidFreeEntitlement", "INFO",
                "passenger=" + passengerId + " entitled=" + entitled);
        return entitled;
    }

    // A rider with an application waiting for staff cannot buy a month pass yet (UNI-90 SPECS 4e E2, E6).
    @Override
    @Transactional(readOnly = true)
    public boolean hasPendingApplication(UUID passengerId) {
        log.info("[EntitlementService.hasPendingApplication] passenger {}", passengerId);
        boolean pending = passengerId != null && passengerEntitlementRepository.existsByPassengerIdAndApprovalStatus(passengerId, "PENDING");
        log.info("[EntitlementService.hasPendingApplication] result={}", pending);
        systemLogService.log("EntitlementService", "hasPendingApplication", "INFO", "passenger=" + passengerId + " pending=" + pending);
        return pending;
    }

    // The entitlement codes in force for the passenger behind a login; empty when the user is not a passenger. Source: UNI-91 SPECS 1.50.
    @Override
    @Transactional(readOnly = true)
    public List<String> activeEntitlementCodes(UUID userAccountId, LocalDate onDate) {
        log.info("[EntitlementService.activeEntitlementCodes] user {} on {}", userAccountId, onDate);
        List<String> codes = passengerRepository.findByUserAccountId(userAccountId)
                .map(passenger -> passengerEntitlementRepository.findActiveEntitlementCodes(passenger.getPassengerId(), onDate))
                .orElse(List.of());
        log.info("[EntitlementService.activeEntitlementCodes] codes={}", codes.size());
        return codes;
    }
}
