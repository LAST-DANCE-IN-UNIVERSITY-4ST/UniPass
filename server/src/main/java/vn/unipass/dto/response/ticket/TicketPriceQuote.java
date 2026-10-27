package vn.unipass.dto.response.ticket;

import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.RiderClass;

/** The price of a time pass for one passenger on one day. The sale module stores ticketPriceId as the price snapshot (srs-06 UP-SALE-02). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketPriceQuote {

    Integer ticketPriceId;
    String productCode;
    RiderClass riderClass;
    Long priceVnd;
    LocalDate onDate;
}
