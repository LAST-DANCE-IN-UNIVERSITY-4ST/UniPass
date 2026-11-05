package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;

/** One statement line for the owner of the wallet. No internal source key (ride/order/payment id) is exposed. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class LedgerEntryResponse {

    @Schema(description = "Immutable ledger line id.", example = "10245")
    Long ledgerEntryId;

    LocalDate businessDate;

    OffsetDateTime postedAt;

    @Schema(description = "TOPUP, TICKET_PURCHASE, FARE_HOLD, FARE_RELEASE, FARE_CHARGE, SUPPLEMENT_CHARGE, REFUND, ADJUSTMENT or REVERSAL.")
    LedgerEntryType entryType;

    @Schema(description = "CR adds to the wallet, DR takes from it.")
    LedgerDirection direction;

    @Schema(description = "Always positive; the sign is carried by direction.", example = "50000")
    Long amountVnd;

    @Schema(description = "Wallet balance right after this line.", example = "550000")
    Long balanceAfterVnd;
}
