package vn.unipass.clearing;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.service.RideQuery;

/**
 * Test double of module Đo's RideQuery: returns the rows a test puts in, nothing by default. Tests use only the locked
 * single-ride fares 8,595 and 18,625 (CLAUDE.md; 03-giao-dien-module §3; UNI-66 Q13).
 */
public class FakeRideQuery implements RideQuery {

    // Metro 2A, station 1 → 2 and station 1 → 12 (CLAUDE.md, mandatory figures).
    public static final long METRO_1_TO_2 = 8_595L;
    public static final long METRO_1_TO_12 = 18_625L;

    private final List<SingleRideFare> fares = new CopyOnWriteArrayList<>();

    public FakeRideQuery returning(SingleRideFare... rows) {
        fares.addAll(List.of(rows));
        return this;
    }

    public void clear() {
        fares.clear();
    }

    @Override
    public List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to) {
        return List.copyOf(fares);
    }

    // The allocation and recommendation jobs are not under test here: no ride of a ticket or of an account.
    @Override
    public List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd) {
        return List.of();
    }

    @Override
    public List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd) {
        return List.of();
    }
}
