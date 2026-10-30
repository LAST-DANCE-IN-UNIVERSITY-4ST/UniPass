package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.RiderClass;

/** One line of an order with the price fixed when it was placed. Stored as JSON by the idempotency service. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketOrderLineResponse {

    @Schema(description = "Position of the line in the order, from 1.")
    Integer lineNo;

    @Schema(description = "Code of the ticket product.", example = "MULTI_MONTH")
    String productCode;

    @Schema(description = "Price class applied: PRIORITY for a rider with an approved priority entitlement, else STANDARD.")
    RiderClass riderClass;

    Integer quantity;

    @Schema(description = "Price of one ticket in VND, fixed when the order was placed.", example = "250000")
    Long unitPriceVnd;

    @Schema(description = "Quantity times unit price, in VND.", example = "250000")
    Long lineAmountVnd;
}
