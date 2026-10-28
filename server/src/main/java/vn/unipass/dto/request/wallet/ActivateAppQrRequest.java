package vn.unipass.dto.request.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ActivateAppQrRequest {

    @Schema(description = "Transit account whose virtual card (APP_QR) is activated. The caller must own it.",
            example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "Tài khoản đi lại không được để trống")
    UUID transitAccountId;
}
