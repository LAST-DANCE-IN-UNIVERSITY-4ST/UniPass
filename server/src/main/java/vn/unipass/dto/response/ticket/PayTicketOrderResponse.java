package vn.unipass.dto.response.ticket;

import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** The result of paying an order: the order (now ISSUED), the payment and the tickets issued. Stored as JSON by the idempotency service. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PayTicketOrderResponse {

    TicketOrderResponse order;
    PaymentResponse payment;
    List<PassengerTicketResponse> tickets;
    /** Wallet balance right after the payment, for the confirmation screen. */
    Long balanceAfterVnd;
}
