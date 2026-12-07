package vn.unipass.dto.request.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Approve a pending entitlement application; the body is optional (UNI-97 SPECS §4.15 Q104).")
public class ApproveEntitlementRequest {

    @Schema(description = "Date of birth the reviewer confirmed from the citizen ID card when the OCR misread it. "
            + "Only used for FREE_ELDERLY; empty keeps the stored date.", example = "1962-05-20")
    LocalDate confirmedDateOfBirth;
}
