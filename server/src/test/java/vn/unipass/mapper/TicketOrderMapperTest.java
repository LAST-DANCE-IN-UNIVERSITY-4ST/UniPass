package vn.unipass.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.PaymentResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.Payment;
import vn.unipass.entity.TicketOrder;
import vn.unipass.entity.TicketOrderLine;
import vn.unipass.enums.AllocationStatus;
import vn.unipass.enums.OrderChannel;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;
import vn.unipass.enums.RiderClass;
import vn.unipass.enums.TicketOrderStatus;

/** UNI-62 TEST.md U4, U5, U6: TicketOrderMapper keeps line order, converts to int, and looks up productCode. */
class TicketOrderMapperTest {

    private final TicketOrderMapper mapper = Mappers.getMapper(TicketOrderMapper.class);

    @Test
    @DisplayName("UNI-62 U4 keeps line order, converts lineNo and quantity to int, and resolves productCode from the code map")
    void u4_keepsLineOrderAndResolvesProductCode() {
        UUID orderId = UUID.randomUUID();
        TicketOrder order = TicketOrder.builder()
                .ticketOrderId(orderId)
                .orderNo("TO-202610-000001")
                .status(TicketOrderStatus.ISSUED)
                .channel(OrderChannel.WEB)
                .currencyCode("VND")
                .subtotalVnd(500_000L)
                .discountVnd(0L)
                .totalAmountVnd(500_000L)
                .paidAmountVnd(500_000L)
                .placedAt(OffsetDateTime.parse("2026-10-30T09:00:00+07:00"))
                .build();
        TicketOrderLine line1 = TicketOrderLine.builder()
                .ticketOrderId(orderId)
                .lineNo((short) 1)
                .ticketProductId(10)
                .riderClassApplied(RiderClass.STANDARD)
                .quantity((short) 2)
                .unitPriceVnd(250_000L)
                .lineAmountVnd(500_000L)
                .build();
        TicketOrderLine line2 = TicketOrderLine.builder()
                .ticketOrderId(orderId)
                .lineNo((short) 2)
                .ticketProductId(20)
                .riderClassApplied(RiderClass.PRIORITY)
                .quantity((short) 1)
                .unitPriceVnd(100_000L)
                .lineAmountVnd(100_000L)
                .build();
        Map<Integer, String> codes = Map.of(10, "MULTI_MONTH", 20, "SINGLE_RIDE");

        TicketOrderResponse response = mapper.toOrderResponse(order, List.of(line1, line2), codes);

        assertThat(response.getLines()).hasSize(2);
        assertThat(response.getLines().get(0).getLineNo()).isEqualTo(1);
        assertThat(response.getLines().get(0).getProductCode()).isEqualTo("MULTI_MONTH");
        assertThat(response.getLines().get(0).getQuantity()).isEqualTo(2);
        assertThat(response.getLines().get(1).getLineNo()).isEqualTo(2);
        assertThat(response.getLines().get(1).getProductCode()).isEqualTo("SINGLE_RIDE");
        assertThat(response.getLines().get(1).getQuantity()).isEqualTo(1);
    }

    @Test
    @DisplayName("UNI-62 U5 copies the ticket and resolves productCode from the code map")
    void u5_copiesTicketAndProductCode() {
        UUID ticketId = UUID.randomUUID();
        PassengerTicket ticket = PassengerTicket.builder()
                .passengerTicketId(ticketId)
                .ticketNo("TK-202610-0000001")
                .ticketProductId(10)
                .riderClassApplied(RiderClass.STANDARD)
                .pricePaidVnd(250_000L)
                .status(PassengerTicketStatus.ISSUED)
                .purchasedAt(OffsetDateTime.parse("2026-10-30T09:05:00+07:00"))
                .allocationStatus(AllocationStatus.PENDING)
                .build();
        Map<Integer, String> codes = Map.of(10, "MULTI_MONTH");

        PassengerTicketResponse response = mapper.toTicketResponse(ticket, codes);

        assertThat(response.getPassengerTicketId()).isEqualTo(ticketId);
        assertThat(response.getTicketNo()).isEqualTo("TK-202610-0000001");
        assertThat(response.getProductCode()).isEqualTo("MULTI_MONTH");
        assertThat(response.getPricePaidVnd()).isEqualTo(250_000L);
    }

    @Test
    @DisplayName("UNI-62 U6 copies the five fields of the payment")
    void u6_copiesPaymentFields() {
        UUID paymentId = UUID.randomUUID();
        OffsetDateTime paidAt = OffsetDateTime.parse("2026-10-30T09:10:00+07:00");
        Payment payment = Payment.builder()
                .paymentId(paymentId)
                .purpose(PaymentPurpose.TICKET_PURCHASE)
                .method(PaymentMethod.WALLET)
                .direction(PaymentDirection.IN)
                .status(PaymentStatus.SUCCEEDED)
                .amountVnd(500_000L)
                .paidAt(paidAt)
                .build();

        PaymentResponse response = mapper.toPaymentResponse(payment);

        assertThat(response.getPaymentId()).isEqualTo(paymentId);
        assertThat(response.getMethod()).isEqualTo(PaymentMethod.WALLET);
        assertThat(response.getStatus()).isEqualTo(PaymentStatus.SUCCEEDED);
        assertThat(response.getAmountVnd()).isEqualTo(500_000L);
        assertThat(response.getPaidAt()).isEqualTo(paidAt);
    }
}
