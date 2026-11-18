package vn.unipass.dto.response.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PassengerTicketStatus;
import vn.unipass.enums.RiderClass;

/** One issued ticket. A time pass starts at ISSUED; it becomes ACTIVE at the first tap (UP-SALE-09, another task). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerTicketResponse {

    UUID passengerTicketId;

    @Schema(description = "Readable ticket number, TK-YYYYMM-#######.", example = "TK-202610-0000001")
    String ticketNo;

    String productCode;
    PassengerTicketStatus status;
    RiderClass riderClass;

    @Schema(description = "Price paid for this ticket in VND.", example = "250000")
    Long pricePaidVnd;

    OffsetDateTime purchasedAt;

    @Schema(description = "Start of the validity window. Empty until the first tap.")
    OffsetDateTime validFrom;

    @Schema(description = "End of the validity window. Empty until the first tap. Set by the server.")
    OffsetDateTime validTo;
}
