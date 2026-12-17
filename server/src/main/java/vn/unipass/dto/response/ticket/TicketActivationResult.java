package vn.unipass.dto.response.ticket;

import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.enums.PassengerTicketStatus;

/** Result of {@link vn.unipass.service.TicketLifecycle#activateOnFirstTap}. Source: UNI-31 Q1. */
public record TicketActivationResult(UUID passengerTicketId, PassengerTicketStatus status, OffsetDateTime validFrom,
        OffsetDateTime validTo) {
}
