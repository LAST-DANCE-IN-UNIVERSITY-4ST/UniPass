package vn.unipass.dto.request.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Reject a pending entitlement application (UNI-102 Q8 b).")
public class RejectEntitlementRequest {

    @NotBlank
    @Size(max = 300)
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "Ảnh thẻ sinh viên không rõ")
    String rejectReason;
}
