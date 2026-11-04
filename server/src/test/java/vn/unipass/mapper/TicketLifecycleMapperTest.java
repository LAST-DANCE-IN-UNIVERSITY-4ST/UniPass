package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.ticket.TicketActivationResult;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.RiderClass;

/** UNI-31 TEST.md U11: TicketLifecycleMapper copies, without a Spring context. */
class TicketLifecycleMapperTest {

    private final TicketLifecycleMapper mapper = Mappers.getMapper(TicketLifecycleMapper.class);

    @Test
    @DisplayName("U11 copies passengerTicketId, status, validFrom and validTo, without computing anything")
    void u11_copiesEveryField() {
        UUID passengerTicketId = UUID.randomUUID();
        OffsetDateTime validFrom = OffsetDateTime.parse("2026-11-02T08:00:00Z");
        OffsetDateTime validTo = validFrom.plusDays(1);
        PassengerTicket ticket = PassengerTicket.builder()
                .passengerTicketId(passengerTicketId)
                .ticketNo("TK-202611-0000001")
                .ticketProductId(1)
                .riderClassApplied(RiderClass.STANDARD)
                .pricePaidVnd(50_000L)
                .status(PassengerTicketStatus.ACTIVE)
                .purchasedAt(validFrom)
                .activatedAt(validFrom)
                .validFrom(validFrom)
                .validTo(validTo)
                .build();

        TicketActivationResult result = mapper.toActivationResult(ticket);

        assertThat(result.passengerTicketId()).isEqualTo(passengerTicketId);
        assertThat(result.status()).isEqualTo(PassengerTicketStatus.ACTIVE);
        assertThat(result.validFrom()).isEqualTo(validFrom);
        assertThat(result.validTo()).isEqualTo(validTo);
    }
}
