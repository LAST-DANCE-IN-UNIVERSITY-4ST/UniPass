package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.UUID;
import vn.unipass.service.EntitlementService;

/**
 * Default of production until module Đo supplies the real EntitlementService: it confirms nobody, so nobody gets the priority price.
 * Not a Spring bean on purpose; TicketPriceServiceImpl uses it only when no EntitlementService bean exists (UNI-25 Q4 a).
 */
public class DenyAllEntitlementService implements EntitlementService {

    @Override
    public boolean hasValidPriorityEntitlement(UUID passengerId, LocalDate onDate) {
        return false;
    }

    @Override
    public boolean hasValidFreeEntitlement(UUID passengerId, LocalDate onDate) {
        return false;
    }
}
