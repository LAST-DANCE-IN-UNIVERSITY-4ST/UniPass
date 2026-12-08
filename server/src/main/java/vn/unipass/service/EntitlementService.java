package vn.unipass.service;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Interface of module Đo (Bảo), used by module Thu (Tuấn Anh) to pick the priority price.
 * Source: docs/specs/architecture/03-giao-dien-module.md (Entitlement), docs/database/03-passenger-identity-entitlement.md §4.4, §4.5.
 */
public interface EntitlementService {

    /**
     * True when the passenger has a priority entitlement in force on the day. The contract (UNI-25 Q3):
     * a tblPassengerEntitlement row with ApprovalStatus = APPROVED, whose type has EntitlementClass = PRIORITY (FREE does not count),
     * ValidFrom not after the day, and ValidTo empty or not before the day (the ValidTo day itself still counts).
     */
    boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate);

    /**
     * True when the passenger has a FREE entitlement in force on the day (same window rule as the priority one, class FREE).
     * A FREE rider needs no ticket, so a ticket order is refused (UNI-97, UNI-90 Q16/Q17 follow-up).
     */
    default boolean hasValidFreeEntitlement(UUID passengerId, LocalDate onDate) {
        return false;
    }

    /**
     * True when the passenger has a concession application waiting for staff (ApprovalStatus = PENDING). While it waits, no month pass
     * is sold, so no price difference has to be refunded later. Source: .vibe/UNI-90/SPECS.md section 4e, E2, E6.
     */
    default boolean hasPendingApplication(UUID passengerId) {
        return false;
    }
}
