package vn.unipass.clearing;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.dto.response.allocation.RouteUsage;
import vn.unipass.service.RideQuery;

/**
 * Test double of module Đo's RideQuery: returns the rows a test puts in, nothing by default. Tests use only the locked
 * single-ride fares 8,595 and 18,625 (CLAUDE.md; 03-giao-dien-module §3; UNI-66 Q13). It also records the date range of each
 * {@code singleRideUsages} call so a test can count the calls (UNI-84 TEST.md T-07, T-08).
 */
public class FakeRideQuery implements RideQuery {

    // Metro 2A, station 1 → 2 and station 1 → 12 (CLAUDE.md, mandatory figures).
    public static final long METRO_1_TO_2 = 8_595L;
    public static final long METRO_1_TO_12 = 18_625L;

    private final List<SingleRideFare> fares = new CopyOnWriteArrayList<>();
    private final List<SingleRideUsage> usages = new CopyOnWriteArrayList<>();
    private final List<LocalDate[]> usageCalls = new CopyOnWriteArrayList<>();

    public FakeRideQuery returning(SingleRideFare... rows) {
        fares.addAll(List.of(rows));
        return this;
    }

    public FakeRideQuery returningUsage(SingleRideUsage... rows) {
        usages.addAll(List.of(rows));
        return this;
    }

    public void clear() {
        fares.clear();
        usages.clear();
        usageCalls.clear();
    }

    /** Date ranges {from, to} of every {@code singleRideUsages} call so far. */
    public List<LocalDate[]> usageCalls() {
        return List.copyOf(usageCalls);
    }

    @Override
    public List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to) {
        return List.copyOf(fares);
    }

    @Override
    public List<SingleRideUsage> singleRideUsages(LocalDate from, LocalDate to) {
        usageCalls.add(new LocalDate[] {from, to});
        return List.copyOf(usages);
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
