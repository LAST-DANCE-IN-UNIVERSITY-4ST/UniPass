package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.OrderChannel;
import vn.unipass.enums.TicketOrderStatus;

/** A ticket order with its lines. Stored as JSON by the idempotency service, so a repeat returns the same body. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketOrderResponse {

    UUID ticketOrderId;

    @Schema(description = "Readable order number, TO-YYYYMM-######.", example = "TO-202610-000001")
    String orderNo;

    @Schema(description = "AWAITING_PAYMENT after placing, ISSUED after a successful payment.")
    TicketOrderStatus status;

    OrderChannel channel;

    @Schema(example = "VND")
    String currencyCode;

    Long subtotalVnd;
    Long discountVnd;

    @Schema(description = "Amount to pay in VND.", example = "250000")
    Long totalAmountVnd;

    Long paidAmountVnd;
    OffsetDateTime placedAt;
    OffsetDateTime paidAt;
    OffsetDateTime issuedAt;
    List<TicketOrderLineResponse> lines;
}
