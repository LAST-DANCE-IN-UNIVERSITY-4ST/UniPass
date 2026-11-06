package vn.unipass.dto.request.identity;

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
@Schema(description = "Reject a pending identity review (UNI-103 Q6 a).")
public class RejectIdentityRequest {

    @NotBlank
    @Size(max = 300)
    @Schema(description = "Mandatory reject reason, max 300 characters.", requiredMode = Schema.RequiredMode.REQUIRED)
    String rejectReason;
}
