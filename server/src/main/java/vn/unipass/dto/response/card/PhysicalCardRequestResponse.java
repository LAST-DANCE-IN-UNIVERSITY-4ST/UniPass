package vn.unipass.dto.response.card;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.CardDeliveryMethod;
import vn.unipass.enums.PhysicalCardRequestStatus;

/** Result of submitting a physical card request. Source: docs/database/06-ticket-sales.md §4.6. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PhysicalCardRequestResponse {

    @Schema(description = "Id of the stored request.")
    UUID physicalCardRequestId;
    @Schema(description = "Human-readable document number.", example = "PCR-202611-000001")
    String requestNo;
    @Schema(description = "Status right after submission.", example = "SUBMITTED")
    PhysicalCardRequestStatus status;
    @Schema(description = "How the card will reach the applicant.")
    CardDeliveryMethod deliveryMethod;
    @Schema(description = "When the request was submitted.")
    OffsetDateTime submittedAt;
}
