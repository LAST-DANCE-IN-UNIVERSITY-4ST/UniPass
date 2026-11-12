package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Extra fields on {@code INSUFFICIENT_BALANCE} so the gate UI can show wallet balance, required hold/charge, and shortfall.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsufficientBalanceData {

    @Schema(description = "Current wallet balance in VND before the refused hold/charge.", example = "10000")
    long balanceVnd;

    @Schema(description = "Amount that would be held or charged in VND (bus: fare through end of route).", example = "18625")
    long requiredAmountVnd;

    @Schema(description = "How much more is needed in VND: requiredAmountVnd − balanceVnd.", example = "8625")
    long shortfallVnd;
}
