package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.FareMediumStatus;
import vn.unipass.enums.MediumType;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FareMediumResponse {

    @Schema(description = "Id of the card.", example = "3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b")
    UUID fareMediumId;
    @Schema(description = "Transit account the card is attached to.", example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID transitAccountId;
    @Schema(description = "Kind of card: APP_QR is the virtual card, NFC_CARD the physical card, CCCD_CHIP the ID card chip.", example = "APP_QR")
    MediumType mediumType;
    @Schema(description = "ACTIVE can be used; BLOCKED, LOST and EXPIRED cannot.", example = "ACTIVE")
    FareMediumStatus status;
    @Schema(description = "Last four characters of the card id or UID, for display. The full UID is never stored or returned.", example = "5a6b")
    String tokenLast4;
    @Schema(description = "When the card was activated.")
    OffsetDateTime issuedAt;
    @Schema(description = "When the card was blocked or reported lost; empty while ACTIVE.", nullable = true)
    OffsetDateTime blockedAt;
}
