package vn.unipass.dto.request.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * The amount to add and the wallet PIN that must be entered for every top-up (MoMo-style). The idempotency key is in
 * the Idempotency-Key header (UNI-72 Q8), the same shape as /ticket-orders. The amount is bounded and must be a
 * multiple of 1,000 VND (UNI-75 Q10); the PIN is verified by {@code WalletPinService} (UNI-75 Q8, Q9).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TopUpRequest {

    @Schema(description = "Top-up amount in VND: a multiple of 1,000, from 10,000 to 20,000,000.", example = "100000",
            minimum = "10000", maximum = "20000000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Số tiền nạp không được để trống")
    @Min(value = 10_000, message = "INVALID_MONEY_AMOUNT")
    @Max(value = 20_000_000, message = "INVALID_MONEY_AMOUNT")
    Long amountVnd;

    @Schema(description = "The wallet PIN, exactly 6 digits.", example = "123456", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PIN_FORMAT_INVALID")
    @Pattern(regexp = "\\d{6}", message = "PIN_FORMAT_INVALID")
    String pin;
}
