package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.TopUpChannel;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletBalanceResponse {

    @Schema(description = "Transit account that owns the wallet.", example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID transitAccountId;
    @Schema(description = "Current balance in VND, an integer. A bus hold is already deducted; do not subtract it again.", example = "100000")
    Long balanceVnd;
    @Schema(description = "Sum of fare holds on rides still open (not tapped out), in VND. 0 when none. Already excluded from balanceVnd.", example = "0")
    Long openHoldVnd;
    @Schema(description = "Amount this top-up posted, in VND. Empty when the call only reads the balance.", example = "50000", nullable = true)
    Long postedAmountVnd;
    @Schema(description = "Overdraft limit in VND, an integer. 0 means no overdraft.", example = "0")
    Long overdraftLimitVnd;
    @Schema(description = "Time the balance last changed.")
    OffsetDateTime updatedAt;
    @Schema(description = "Ledger line the top-up wrote. Empty when only the balance is read.", example = "1042", nullable = true)
    Long ledgerEntryId;
    @Schema(description = "Passenger name printed on the top-up receipt. Empty when only the balance is read.", nullable = true)
    String payerName;
    @Schema(description = "Email the receipt was addressed to. Empty when only the balance is read or the account has no email.", nullable = true)
    String receiptEmail;
    @Schema(description = "True when the receipt mail was accepted by the mail server. False when it was not sent. Empty on a balance read or on a repeated top-up key.", nullable = true)
    Boolean receiptEmailed;
    @Schema(description = "How a top-up reaches the wallet now: GATEWAY_SANDBOX (simulated money), GATEWAY_LIVE, DIRECT_DEMO (credited at once, demo only) or NONE. Only filled when the call reads the balance.", nullable = true)
    TopUpChannel topUpChannel;
}
