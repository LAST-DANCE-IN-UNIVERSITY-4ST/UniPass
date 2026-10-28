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
public class QrCodeResponse {

    @Schema(description = "Card the QR belongs to.", example = "3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b")
    UUID fareMediumId;
    @Schema(description = "Text to draw as the QR: UP1.<card id>.<issued-at in epoch seconds>.<signature>. Fetch a new one every 30 seconds.",
            example = "UP1.3f2b8c1e-5d0a-4b7e-8a39-1c2d3e4f5a6b.1793000000.Zm9v")
    String qrCode;
    @Schema(description = "When this QR was issued.")
    OffsetDateTime issuedAt;
    @Schema(description = "Last moment before this QR stops being accepted: 30 seconds after it was issued.")
    OffsetDateTime expiresAt;
}
