package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.PaymentStatus;

/**
 * What the public return check shows. There is no session on that call, so it carries no payment id, no wallet id and
 * no gateway token (UNI-80 Q16, PLAN G6).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TopUpReturnResponse {

    @Schema(description = "PENDING until the gateway confirms; SUCCEEDED once the wallet is credited; FAILED, CANCELLED when it will not be.")
    PaymentStatus status;
    @Schema(description = "Requested amount in VND, an integer.", example = "100000")
    Long amountVnd;
    @Schema(description = "ZaloPay app_trans_id of the order, the code the rider can quote to support.", example = "261111_0b1d1a522b864e0e9a380f4f6d9b2a11")
    String appTransId;
    @Schema(description = "When the request stops being payable (15 minutes after creation).")
    OffsetDateTime expiresAt;
    @Schema(description = "When the wallet was credited. Empty until the payment succeeds.", nullable = true)
    OffsetDateTime paidAt;
    @Schema(description = "True when the money moves through the gateway sandbox, so the screen must say it is simulated money.")
    boolean sandbox;
}
