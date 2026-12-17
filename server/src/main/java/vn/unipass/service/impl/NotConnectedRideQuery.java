package vn.unipass.service.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.service.RideQuery;

/**
 * Default of production until module Đo supplies the real RideQuery: it refuses, so no window is allocated on guessed
 * rides. Not a Spring bean on purpose; PassAllocationServiceImpl uses it only when no RideQuery bean exists (UNI-32 Q2,
 * same pattern as NotConnectedNetworkQuery, UNI-27 D1).
 */
public class NotConnectedRideQuery implements RideQuery {

    private static final String MESSAGE = "RideQuery of module Đo is not connected yet";

    @Override
    public List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        throw new IllegalStateException(MESSAGE);
    }

    @Override
    public List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd) {
        throw new IllegalStateException(MESSAGE);
    }
}
