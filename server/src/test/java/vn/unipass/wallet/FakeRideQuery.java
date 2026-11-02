package vn.unipass.wallet;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.service.RideQuery;

/**
 * Fake of module Đo's RideQuery for UNI-32/UNI-37 tests. A test stubs the rides of one (ticket, window) or one
 * (account, window); an un-stubbed window answers an empty list, the same as a window never ridden in (UNI-32 §1.E,
 * Q2; UNI-37 Q1).
 */
public class FakeRideQuery implements RideQuery {

    private final Map<String, List<RouteUsage>> ticketStubs = new ConcurrentHashMap<>();
    private final Map<String, List<RouteUsage>> accountStubs = new ConcurrentHashMap<>();

    public void stub(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd, List<RouteUsage> usages) {
        ticketStubs.put(key(passengerTicketId, windowStart, windowEnd), usages);
    }

    public void stubAccount(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd, List<RouteUsage> usages) {
        accountStubs.put(key(transitAccountId, observationStart, observationEnd), usages);
    }

    public void clear() {
        ticketStubs.clear();
        accountStubs.clear();
    }

    @Override
    public List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return ticketStubs.getOrDefault(key(passengerTicketId, windowStart, windowEnd), List.of());
    }

    @Override
    public List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd) {
        return accountStubs.getOrDefault(key(transitAccountId, observationStart, observationEnd), List.of());
    }

    private static String key(UUID id, LocalDate start, LocalDate end) {
        return id + "|" + start + "|" + end;
    }
}
