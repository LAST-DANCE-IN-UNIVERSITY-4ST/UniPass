package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PaymentStatus;

/** One top-up request sent to the payment gateway, and where it stands (UNI-79 Q11). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TopUpRequestResponse {

    @Schema(description = "Id of the payment line that tracks this top-up.", example = "0b1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID paymentId;
    @Schema(description = "Transit account the money will be added to.", example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID transitAccountId;
    @Schema(description = "Requested amount in VND, an integer.", example = "100000")
    Long amountVnd;
    @Schema(description = "PENDING until the gateway confirms; SUCCEEDED once the wallet is credited; FAILED, CANCELLED when it will not be.")
    PaymentStatus status;
    @Schema(description = "The signed gateway page to send the browser to. Only filled when the request is created; empty when only the status is read.",
            nullable = true)
    String paymentUrl;
    @Schema(description = "Token for ZaloPay.payOrder inside the ZaloPay app. Empty when only the status is read.", nullable = true)
    String zpTransToken;
    @Schema(description = "ZaloPay app id passed to payOrder. 0 when only the status is read.")
    int appId;
    @Schema(description = "ZaloPay app_trans_id. The result page sends it back so the server can query the order.", nullable = true)
    String appTransId;
    @Schema(description = "When the request stops being payable (15 minutes after creation).")
    OffsetDateTime expiresAt;
    @Schema(description = "When the request was created.")
    OffsetDateTime createdAt;
    @Schema(description = "True when the money moves through the gateway sandbox, so the screen must say it is simulated money.")
    boolean sandbox;
}
