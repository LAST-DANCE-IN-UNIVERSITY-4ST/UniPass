package vn.unipass.dto.response.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Entitlement catalog row that requires evidence (UNI-102 Q1 a).")
public class EntitlementTypeResponse {

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "1")
    Short entitlementTypeId;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PRIORITY_STUDENT")
    String entitlementCode;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PRIORITY_STUDENT")
    String entitlementName;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PRIORITY")
    String entitlementClass;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
    Boolean requiresEvidence;
}
