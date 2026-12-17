package vn.unipass.dto.response.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Metadata of one uploaded entitlement evidence image (UNI-102 Q3 b, Q10 a).")
public class EntitlementEvidenceResponse {

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    Long evidenceId;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "STUDENT_CARD")
    String documentType;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "ab12…")
    String sha256;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    OffsetDateTime uploadedAt;

    @Schema(description = "ACCEPTED or REJECTED by staff; null until reviewed. UNI-97 SPECS §4.18 Q128", example = "REJECTED")
    String reviewStatus;

    @Schema(description = "Staff note for this part when it was rejected. UNI-97 SPECS §4.18 Q125", example = "Thẻ sinh viên đã hết hạn")
    String rejectReason;
}
