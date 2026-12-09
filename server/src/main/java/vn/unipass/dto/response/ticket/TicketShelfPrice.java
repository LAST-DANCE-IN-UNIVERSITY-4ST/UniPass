package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * One sellable time pass as the buy screen shows it: the standard price, the priority price when the product allows it,
 * and the price this passenger would pay today. Amounts come from tblTicketPrice. The screen does not halve a price.
 * Source: docs/database/06-ticket-sales.md §6 mục 1; 04 §4.4, §4.5.
 */
@Schema(description = "Catalog price of one time pass for the signed-in passenger.")
public record TicketShelfPrice(
        @Schema(example = "MULTI_MONTH") String productCode,
        @Schema(description = "True only for the month pass.") boolean allowsPriorityPrice,
        @Schema(description = "STANDARD price in VND.") long standardPriceVnd,
        @Schema(description = "PRIORITY price in VND, or null when this product has no priority price.") Long priorityPriceVnd,
        @Schema(description = "STANDARD or PRIORITY, the class this passenger pays.") String appliedRiderClass,
        @Schema(description = "The price this passenger pays today, in VND.") long appliedPriceVnd,
        @Schema(description = "True when this is a month pass and the passenger has a concession application waiting for staff; the pass cannot be bought until it is approved or rejected.")
        boolean blockedByPendingReview) {
}
