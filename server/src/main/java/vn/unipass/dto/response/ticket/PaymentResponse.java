package vn.unipass.dto.response.ticket;

import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentStatus;

/** The payment row written for an order. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentResponse {

    UUID paymentId;
    PaymentMethod method;
    PaymentStatus status;
    Long amountVnd;
    OffsetDateTime paidAt;
}
