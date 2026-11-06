package vn.unipass.dto.request.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** Sets or changes the wallet PIN. currentPin is checked by the service, not validated here, since it is required only when a PIN already exists (UNI-75 Q8). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SetWalletPinRequest {

    @Schema(description = "Current PIN, required only when one is already set.", example = "123456")
    String currentPin;

    @Schema(description = "New PIN, exactly 6 digits.", example = "654321", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "PIN_FORMAT_INVALID")
    @Pattern(regexp = "\\d{6}", message = "PIN_FORMAT_INVALID")
    String newPin;
}
