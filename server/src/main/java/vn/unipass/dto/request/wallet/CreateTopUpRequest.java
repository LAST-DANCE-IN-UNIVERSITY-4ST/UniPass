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
 * Asks for a top-up through the payment gateway: the amount and the wallet PIN (UNI-79 Q11, same limits and PIN rule as
 * UNI-75 Q8 to Q10). The idempotency key is in the Idempotency-Key header.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateTopUpRequest {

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
