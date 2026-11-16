package vn.unipass.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.unipass.dto.request.ticket.CreateTicketOrderRequest;
import vn.unipass.dto.request.ticket.PayTicketOrderRequest;
import vn.unipass.dto.request.ticket.TicketOrderLineRequest;
import vn.unipass.dto.response.allocation.TimePassForAllocation;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.service.SalesQuery;
import vn.unipass.service.TicketLifecycle;

/** UNI-32 TEST.md T6, T15: SalesQuery, called directly as the allocation job would (no login, no HTTP, UNI-32 §1.B). */
class SalesQueryScenarioTest extends TicketSalesScenarioSupport {

    private static final OffsetDateTime AT = OffsetDateTime.parse("2026-11-02T08:00:00Z");

    @Autowired
    private SalesQuery salesQuery;

    @Autowired
    private TicketLifecycle lifecycle;

    private UUID buy(Wallet w, String productCode) throws Exception {
        CreateTicketOrderRequest request = CreateTicketOrderRequest.builder().transitAccountId(w.transitAccountId())
                .lines(List.of(TicketOrderLineRequest.builder().productCode(productCode).quantity(1).build())).build();
        var placed = asRider(w, () -> orders.createOrder(request, clientKey()).body());
        asRider(w, () -> orders.payOrder(placed.getTicketOrderId(),
                PayTicketOrderRequest.builder().method(PaymentMethod.WALLET).pin(PIN).build(), clientKey()).body());
        return w.transitAccountId();
    }

    @Test
    @DisplayName("UNI-32 T6 timePassesActivatedBy excludes an ISSUED ticket and includes an activated (ACTIVE) one (B3)")
    void t6_onlyActivatedTicketsReturned() throws Exception {
        Wallet issuedOnly = rider(false, 100_000);
        UUID issuedAccount = buy(issuedOnly, "MULTI_DAY");

        Wallet activated = rider(false, 100_000);
        UUID activatedAccount = buy(activated, "MULTI_DAY");
        lifecycle.activateOnFirstTap(activatedAccount, AT);

        List<TimePassForAllocation> result = salesQuery.timePassesActivatedBy(AT.plusDays(1));

        assertThat(result).extracting(TimePassForAllocation::passengerTicketId)
                .doesNotContain(ticketIdOf(issuedAccount)).contains(ticketIdOf(activatedAccount));
    }

    @Test
    @DisplayName("UNI-32 T15 timePassesActivatedBy excludes a CANCELLED ticket even though it has an ActivatedAt (B3, review F3)")
    void t15_cancelledTicketExcluded() throws Exception {
        Wallet w = rider(false, 100_000);
        UUID account = buy(w, "MULTI_DAY");
        lifecycle.activateOnFirstTap(account, AT);
        UUID ticketId = ticketIdOf(account);
        admin().update("update tblPassengerTicket set Status = 'CANCELLED' where PassengerTicketId = ?", ticketId);

        List<TimePassForAllocation> result = salesQuery.timePassesActivatedBy(AT.plusDays(1));

        assertThat(result).extracting(TimePassForAllocation::passengerTicketId).doesNotContain(ticketId);
    }

    private UUID ticketIdOf(UUID transitAccountId) {
        return admin().queryForObject("select PassengerTicketId from tblPassengerTicket where TransitAccountId = ?", UUID.class,
                transitAccountId);
    }
}
