package vn.unipass.mapper;

import java.util.List;
import java.util.Map;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.dto.response.ticket.PassengerTicketResponse;
import vn.unipass.dto.response.ticket.PaymentResponse;
import vn.unipass.dto.response.ticket.TicketOrderLineResponse;
import vn.unipass.dto.response.ticket.TicketOrderResponse;
import vn.unipass.entity.Payment;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.entity.TicketOrder;
import vn.unipass.entity.TicketOrderLine;

@Mapper(componentModel = "spring")
public interface TicketOrderMapper {

    // An order and its lines, in the line order they were placed. Source: srs-06 06 §4.2, §4.3.
    @Mapping(target = "ticketOrderId", source = "order.ticketOrderId")
    @Mapping(target = "orderNo", source = "order.orderNo")
    @Mapping(target = "status", source = "order.status")
    @Mapping(target = "channel", source = "order.channel")
    @Mapping(target = "currencyCode", source = "order.currencyCode")
    @Mapping(target = "subtotalVnd", source = "order.subtotalVnd")
    @Mapping(target = "discountVnd", source = "order.discountVnd")
    @Mapping(target = "totalAmountVnd", source = "order.totalAmountVnd")
    @Mapping(target = "paidAmountVnd", source = "order.paidAmountVnd")
    @Mapping(target = "placedAt", source = "order.placedAt")
    @Mapping(target = "paidAt", source = "order.paidAt")
    @Mapping(target = "issuedAt", source = "order.issuedAt")
    @Mapping(target = "lines", source = "lines")
    TicketOrderResponse toOrderResponse(TicketOrder order, List<TicketOrderLine> lines, @Context Map<Integer, String> codes);

    // One priced line of an order; productCode comes from the code lookup, not the entity. Source: 06 §4.3.
    @Mapping(target = "lineNo", source = "line.lineNo")
    @Mapping(target = "productCode", source = "line.ticketProductId", qualifiedByName = "productCodeOf")
    @Mapping(target = "riderClass", source = "line.riderClassApplied")
    @Mapping(target = "quantity", source = "line.quantity")
    @Mapping(target = "unitPriceVnd", source = "line.unitPriceVnd")
    @Mapping(target = "lineAmountVnd", source = "line.lineAmountVnd")
    TicketOrderLineResponse toLineResponse(TicketOrderLine line, @Context Map<Integer, String> codes);

    // One issued ticket; productCode comes from the code lookup, not the entity. Source: 06 §3, §4.4.
    @Mapping(target = "passengerTicketId", source = "ticket.passengerTicketId")
    @Mapping(target = "ticketNo", source = "ticket.ticketNo")
    @Mapping(target = "productCode", source = "ticket.ticketProductId", qualifiedByName = "productCodeOf")
    @Mapping(target = "status", source = "ticket.status")
    @Mapping(target = "riderClass", source = "ticket.riderClassApplied")
    @Mapping(target = "pricePaidVnd", source = "ticket.pricePaidVnd")
    @Mapping(target = "purchasedAt", source = "ticket.purchasedAt")
    @Mapping(target = "validFrom", source = "ticket.validFrom")
    @Mapping(target = "validTo", source = "ticket.validTo")
    PassengerTicketResponse toTicketResponse(PassengerTicket ticket, @Context Map<Integer, String> codes);

    // The payment row written for an order. Source: 06 §4.5.
    @Mapping(target = "paymentId", source = "payment.paymentId")
    @Mapping(target = "method", source = "payment.method")
    @Mapping(target = "status", source = "payment.status")
    @Mapping(target = "amountVnd", source = "payment.amountVnd")
    @Mapping(target = "paidAt", source = "payment.paidAt")
    PaymentResponse toPaymentResponse(Payment payment);

    // Product code by product id, from the map the service built; missing key stays null as Map.get does.
    @Named("productCodeOf")
    default String productCodeOf(Integer ticketProductId, @Context Map<Integer, String> codes) {
        return codes.get(ticketProductId);
    }
}
