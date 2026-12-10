package vn.unipass.dto.response.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Passenger entitlement application with evidence metadata (UNI-102).")
public class EntitlementApplicationResponse {

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    UUID passengerEntitlementId;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    UUID passengerId;

    @Schema(description = "Passenger display name at review time")
    String passengerFullName;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PRIORITY_STUDENT")
    String entitlementCode;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PRIORITY")
    String entitlementClass;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "PENDING")
    String approvalStatus;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    LocalDate validFrom;

    LocalDate validTo;

    @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "APP")
    String sourceChannel;

    String issuerName;

    String issuerReference;

    @Schema(description = "Expiry printed on the proof document (student card, worker confirm, …). Not UniPass ValidTo.")
    String documentExpiry;

    UUID reviewedBy;

    OffsetDateTime reviewedAt;

    String rejectReason;

    @Schema(description = "Result of comparing the proof with the citizen ID, one line per check; null when it was not compared")
    String matchNote;

    @Schema(description = "Date of birth on file (citizen ID, else profile). Filled only for FREE_ELDERLY in the review list so staff can confirm or correct it; null otherwise. UNI-97 SPECS §4.15 Q104")
    LocalDate passengerDateOfBirth;

    @Schema(description = "Review status of the newest citizen ID of this passenger (PENDING, APPROVED, REJECTED). Filled only for a PENDING application in the review list, so staff know whether the citizen ID can be rejected with it. UNI-97 SPECS §4.17 Q119")
    String passengerIdentityReviewStatus;

    List<EntitlementEvidenceResponse> evidenceFiles;
}
