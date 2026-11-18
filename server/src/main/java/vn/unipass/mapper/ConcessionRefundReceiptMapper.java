package vn.unipass.mapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import vn.unipass.dto.response.refund.ConcessionRefundReceiptResponse;
import vn.unipass.entity.ConcessionRefundLine;
import vn.unipass.entity.ConcessionRefundReceipt;

/** Turns a refund receipt and its lines into the response. Source: .vibe/UNI-90/PLAN.md B4. */
@Mapper(componentModel = "spring")
public interface ConcessionRefundReceiptMapper {

    /** The ticket number and product code the lines print, looked up by the service. */
    record TicketInfo(String ticketNo, String productCode) {}

    @Mapping(target = "receiptId", source = "receipt.concessionRefundReceiptId")
    @Mapping(target = "receiptNo", source = "receipt.receiptNo")
    @Mapping(target = "approvedAt", source = "receipt.approvedAt")
    @Mapping(target = "totalRefundVnd", source = "receipt.totalRefundVnd")
    @Mapping(target = "balanceAfterVnd", source = "receipt.balanceAfterVnd")
    @Mapping(target = "entitlementName", source = "entitlementName")
    @Mapping(target = "holderName", source = "holderName")
    @Mapping(target = "legalBasis", source = "legalBasis")
    @Mapping(target = "lines", source = "lines")
    ConcessionRefundReceiptResponse toResponse(ConcessionRefundReceipt receipt, String entitlementName, String holderName,
            String legalBasis, List<ConcessionRefundLine> lines, @Context Map<UUID, TicketInfo> tickets);

    @Mapping(target = "ticketNo", source = "passengerTicketId", qualifiedByName = "ticketNo")
    @Mapping(target = "productCode", source = "passengerTicketId", qualifiedByName = "productCode")
    @Mapping(target = "validityDays", source = "validityDays")
    @Mapping(target = "refundDays", source = "refundDays")
    ConcessionRefundReceiptResponse.Line toLine(ConcessionRefundLine line, @Context Map<UUID, TicketInfo> tickets);

    @Named("ticketNo")
    default String ticketNo(UUID passengerTicketId, @Context Map<UUID, TicketInfo> tickets) {
        TicketInfo info = tickets.get(passengerTicketId);
        return info == null ? "" : info.ticketNo();
    }

    @Named("productCode")
    default String productCode(UUID passengerTicketId, @Context Map<UUID, TicketInfo> tickets) {
        TicketInfo info = tickets.get(passengerTicketId);
        return info == null ? "" : info.productCode();
    }
}
