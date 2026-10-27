package vn.unipass.fare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.response.ticket.TicketPriceQuote;
import vn.unipass.enums.RiderClass;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;
import vn.unipass.service.TicketPriceService;

/** UNI-25 TEST.md T17: with no EntitlementService bean (module Đo not connected yet) nobody gets the priority price (Q4 a). */
class TicketPriceDefaultEntitlementScenarioTest extends FareScenarioSupport {

    private static final UUID ANY_PASSENGER = UUID.fromString("00000000-0000-4000-8000-0000000000c1");

    @Autowired
    private TicketPriceService ticketPriceService;

    @Test
    @DisplayName("UNI-25 T17a default Entitlement, empty class: STANDARD 500,000 VND for any passenger (Q4 a)")
    void t17a_autoIsStandardForEveryone() {
        TicketPriceQuote quote = ticketPriceService.getTimePassPrice("MULTI_MONTH", ANY_PASSENGER, null, D0);

        assertThat(quote.getRiderClass()).isEqualTo(RiderClass.STANDARD);
        assertThat(quote.getPriceVnd()).isEqualTo(500000L);
    }

    @Test
    @DisplayName("UNI-25 T17b default Entitlement, PRIORITY requested: PRIORITY_PRICE_NOT_ALLOWED (Q4 a)")
    void t17b_priorityRefusedForEveryone() {
        assertThatThrownBy(() -> ticketPriceService.getTimePassPrice("MULTI_MONTH", ANY_PASSENGER, RiderClass.PRIORITY, D0))
                .isInstanceOf(AppException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PRIORITY_PRICE_NOT_ALLOWED);
    }
}
