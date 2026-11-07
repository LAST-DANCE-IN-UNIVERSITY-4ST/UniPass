package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.LedgerCardKind;
import vn.unipass.enums.LedgerDirection;
import vn.unipass.enums.LedgerEntryType;
import vn.unipass.enums.LedgerSummaryCode;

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

    @Schema(description = "LINE is one ledger row. TRIP folds the hold and the release of one ride into one card.")
    LedgerCardKind cardKind;

    @Schema(description = "Which sentence to show. Empty for a top-up, a refund, an adjustment or a reversal.", nullable = true)
    LedgerSummaryCode summaryCode;

    @Schema(description = "Route name of the ride this line belongs to.", nullable = true, example = "Tuyến 2A")
    String routeName;

    @Schema(description = "Stop where the passenger boarded.", nullable = true)
    String boardingStopName;

    @Schema(description = "Stop where the passenger alighted. Empty while the ride is still open.", nullable = true)
    String alightingStopName;

    @Schema(description = "Hold amount of the ride, in VND. Set on a trip card.", nullable = true, example = "12000")
    Long heldVnd;

    @Schema(description = "Release amount of the ride, in VND. Set on a trip card.", nullable = true, example = "4500")
    Long releasedVnd;

    @Schema(description = "Held minus released, in VND. The part of the hold the ride kept. Set on a trip card.", nullable = true, example = "7500")
    Long paidVnd;
}
