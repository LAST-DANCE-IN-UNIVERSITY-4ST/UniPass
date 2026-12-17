package vn.unipass.dto.request.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "A part staff found wrong, with its own note shown to the passenger (UNI-97 SPECS §4.18 Q125).")
public class RejectPart {

    @NotNull
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PROOF")
    EntitlementRejectPart part;

    @NotBlank
    @Size(max = 300)
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Thẻ sinh viên đã hết hạn")
    String reason;
}
