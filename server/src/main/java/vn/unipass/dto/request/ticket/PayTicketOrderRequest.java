package vn.unipass.dto.request.ticket;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PaymentMethod;

/** The request to pay an order. Only WALLET is supported in the demo (UNI-30 Q1 a). The wallet PIN confirms every payment above 0 VND (UNI-90 Q15). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PayTicketOrderRequest {

    @Schema(description = "How to pay. Only WALLET is supported for now.", example = "WALLET")
    @NotNull(message = "Cách thanh toán là bắt buộc")
    PaymentMethod method;

    @Schema(description = "The 6-digit wallet PIN. Required for an order above 0 VND, ignored for a free order.", example = "123456")
    String pin;
}
