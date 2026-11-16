package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Builder;

/** A legal document the ticket prices rest on, shown on the order confirmation screen. */
@Builder
public record LegalDocumentResponse(
        @Schema(description = "Stable document code", example = "QD_3316_2025") String documentCode,
        @Schema(description = "Official number of the document", example = "3316/QĐ-UBND") String documentNo,
        @Schema(description = "Title of the document") String title,
        @Schema(description = "Body that issued the document") String issuingBody,
        @Schema(description = "Date the document takes effect") LocalDate effectiveDate) {
}
