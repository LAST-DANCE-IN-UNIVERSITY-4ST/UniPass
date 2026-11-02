package vn.unipass.wallet;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.service.RideQuery;

/**
 * Fake of module Đo's RideQuery for UNI-32 tests. A test stubs the rides of one (ticket, window); an un-stubbed window
 * answers an empty list, the same as a window the ticket never rode in (UNI-32 §1.E, Q2).
 */
public class FakeRideQuery implements RideQuery {

    private final Map<String, List<RouteUsage>> stubs = new ConcurrentHashMap<>();

    public void stub(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd, List<RouteUsage> usages) {
        stubs.put(key(passengerTicketId, windowStart, windowEnd), usages);
    }

    public void clear() {
        stubs.clear();
    }

    @Override
    public List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return stubs.getOrDefault(key(passengerTicketId, windowStart, windowEnd), List.of());
    }

    private static String key(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return passengerTicketId + "|" + windowStart + "|" + windowEnd;
    }
}
