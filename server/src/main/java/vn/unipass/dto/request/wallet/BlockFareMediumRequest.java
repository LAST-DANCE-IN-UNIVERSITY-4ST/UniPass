package vn.unipass.dto.request.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class BlockFareMediumRequest {

    @Schema(description = "True when the card is reported lost (status LOST); false or empty blocks it (status BLOCKED).", example = "false")
    Boolean lost;

    @Schema(description = "Why the card is blocked, at most 200 characters.", example = "Mất điện thoại", maxLength = 200,
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "BLOCK_REASON_REQUIRED")
    @Size(max = 200, message = "Lý do khóa thẻ tối đa 200 ký tự")
    String reason;
}
