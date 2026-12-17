package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.domain.clearing.SingleRideFare;
import vn.unipass.domain.clearing.SingleRideUsage;
import vn.unipass.dto.response.allocation.RouteUsage;

/**
 * Interface of module Đo (Bảo), used by module Thu for the DTi allocation job and the ticket-recommendation job. Until
 * Bảo supplies the real one, tests use a fake and production uses a default that refuses, the same shape as
 * {@link NetworkQuery}.
 * The settlement run (module Chia & Duyệt) also reads single-ride revenue through it. Source: docs/specs/architecture/03-giao-dien-module.md
 * (RideQuery); 08-revenue-clearing.md §1; UNI-32 Q2; UNI-37 Q1; srs-08 UP-CLR-02, Q90.
 */
public interface RideQuery {

    /**
     * Per-route boardings and distance of the given ticket's rides whose BusinessDate falls in [windowStart, windowEnd].
     * Only rides of this ticket; a ticket not used in the window answers an empty list.
     */
    List<RouteUsage> ridesOfTicketInWindow(UUID passengerTicketId, LocalDate windowStart, LocalDate windowEnd);

    /**
     * Per-route boardings and distance of every ride of this account (across every ticket or fare medium it used) whose
     * BusinessDate falls in [observationStart, observationEnd], for the ticket-recommendation history (UNI-37 Q1).
     * An account not used in the window answers an empty list.
     */
    List<RouteUsage> ridesOfAccountInWindow(UUID transitAccountId, LocalDate observationStart, LocalDate observationEnd);

    /**
     * Single-ride fares summed per organization, route and business date from {@code from} to {@code to} (both included),
     * for the settlement run. Which rides count (paid by wallet, no cash, no free entitlement, no time pass) is the
     * provider's rule. The default answers with no rides, so a run has no SINGLE_RIDE line until module Đo overrides it
     * (srs-08 UP-CLR-02, UP-CLR-18, Q11, Q82, Q83, Q90; UNI-66 Q3).
     */
    default List<SingleRideFare> singleRideFares(LocalDate from, LocalDate to) {
        return List.of();
    }

    /**
     * Rides, metres and route of the same rides {@link #singleRideFares} sums, per organization, route and business date from
     * {@code from} to {@code to} (both included), so a SINGLE_RIDE line can show its kilometres. Display only. The default
     * answers with no rows (UNI-84 SPECS B6, Q2, Q3, Q5, Q9).
     */
    default List<SingleRideUsage> singleRideUsages(LocalDate from, LocalDate to) {
        return List.of();
    }
}
