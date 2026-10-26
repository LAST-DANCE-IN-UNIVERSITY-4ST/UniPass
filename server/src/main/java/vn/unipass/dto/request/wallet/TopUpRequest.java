package vn.unipass.dto.request.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TopUpRequest {

    @Schema(description = "Top-up amount in VND, a positive integer.", example = "100000", minimum = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Số tiền nạp không được để trống")
    @Positive(message = "Số tiền nạp phải lớn hơn 0")
    Long amountVnd;

    @Schema(description = "Client-generated key for safe retries. Accepted but not enforced yet: sending the same key twice still adds the amount twice.")
    String idempotencyKey;
}
