package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletBalanceResponse {

    @Schema(description = "Transit account that owns the wallet.", example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID transitAccountId;
    @Schema(description = "Current balance in VND, an integer.", example = "100000")
    Long balanceVnd;
    @Schema(description = "Overdraft limit in VND, an integer. 0 means no overdraft.", example = "0")
    Long overdraftLimitVnd;
    @Schema(description = "Time the balance last changed.")
    OffsetDateTime updatedAt;
    @Schema(description = "Ledger line the top-up wrote. Empty when only the balance is read.", example = "1042", nullable = true)
    Long ledgerEntryId;
}
