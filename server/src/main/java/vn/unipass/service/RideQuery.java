package vn.unipass.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import vn.unipass.dto.response.allocation.RouteUsage;

/**
 * Interface of module Đo (Bảo), used by module Thu for the DTi allocation job and the ticket-recommendation job. Until
 * Bảo supplies the real one, tests use a fake and production uses a default that refuses, the same shape as
 * {@link NetworkQuery}.
 * Source: docs/specs/architecture/03-giao-dien-module.md (RideQuery); 08-revenue-clearing.md §1; UNI-32 Q2; UNI-37 Q1.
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
}
