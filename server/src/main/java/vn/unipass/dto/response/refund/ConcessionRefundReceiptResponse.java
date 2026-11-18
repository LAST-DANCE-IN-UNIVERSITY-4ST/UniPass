package vn.unipass.dto.response.refund;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * The refund bill a rider opens from the refund notification. Amounts are integer VND; the screen only formats them.
 * Source: .vibe/UNI-90/SPECS.md 4b R6 to R9.
 */
@Schema(description = "Refund bill of a concession approved after month passes were bought.")
public record ConcessionRefundReceiptResponse(
        UUID receiptId,
        @Schema(description = "Readable bill number, HT-YYYYMM-######.", example = "HT-202611-000001") String receiptNo,
        @Schema(description = "Name of the approved concession.") String entitlementName,
        @Schema(description = "Full name of the ticket holder.") String holderName,
        @Schema(description = "Legal document the concession rests on, empty when unknown.") String legalBasis,
        @Schema(description = "When the concession was approved.") OffsetDateTime approvedAt,
        @Schema(description = "Total refunded to the wallet, VND.", example = "30000") long totalRefundVnd,
        @Schema(description = "Wallet balance after the refund, VND.") long balanceAfterVnd,
        List<Line> lines) {

    /** One refunded month pass. */
    public record Line(
            @Schema(description = "Ticket number.") String ticketNo,
            @Schema(description = "Product code of the pass.") String productCode,
            @Schema(description = "Price the rider paid, VND.") long standardPriceVnd,
            @Schema(description = "Price of the concession class, VND.") long concessionPriceVnd,
            @Schema(description = "Standard price minus concession price, VND.") long differenceVnd,
            @Schema(description = "Days of validity of the pass.") int validityDays,
            @Schema(description = "Days on or after the approval day that the refund covers.") int refundDays,
            @Schema(description = "First day the concession applies.") LocalDate effectiveFrom,
            @Schema(description = "Refunded for this pass, VND (rounded down).") long refundVnd) {
    }
}
