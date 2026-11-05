package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Whether the wallet PIN is set, and whether it is currently locked out from wrong attempts (UNI-75 Q8). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class WalletPinStatusResponse {

    @Schema(description = "True once a PIN has been set at least once.")
    boolean pinSet;

    @Schema(description = "Set only while a lockout from wrong attempts is in effect.")
    OffsetDateTime lockedUntil;
}
