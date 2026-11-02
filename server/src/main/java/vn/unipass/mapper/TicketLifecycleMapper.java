package vn.unipass.mapper;

import org.mapstruct.Mapper;
import vn.unipass.dto.response.ticket.TicketActivationResult;
import vn.unipass.entity.PassengerTicket;

/** Entity to DTO for {@link vn.unipass.service.TicketLifecycle}. No logic, no repository. Source: UNI-31 §2. */
@Mapper(componentModel = "spring")
public interface TicketLifecycleMapper {

    /** Copies passengerTicketId, status, validFrom and validTo; does not compute or round anything. */
    TicketActivationResult toActivationResult(PassengerTicket ticket);
}
