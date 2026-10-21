package vn.unipass.dto.response.wallet;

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

    UUID transitAccountId;
    Long balanceVnd;
    Long overdraftLimitVnd;
    OffsetDateTime updatedAt;
}
