package vn.unipass.dto.response.identity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.PassengerVerificationLevel;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Passenger identity verification status for Profile (UNI-103).")
public class PassengerIdentityStatusResponse {

    @Schema(description = "Current VerificationLevel on tblPassenger.")
    PassengerVerificationLevel verificationLevel;

    @Schema(description = "True when level is EKYC_ID or COUNTER_VERIFIED.")
    boolean verifiedEnoughForEntitlement;

    @Schema(description = "Latest identity row id, if any.")
    Long passengerIdentityId;

    @Schema(description = "Identity type of the latest row.")
    IdentityType identityType;

    @Schema(description = "Masked last 4 digits of the ID number.")
    String idNumberLast4;

    @Schema(description = "Counter-review status of the latest row.")
    IdentityReviewStatus reviewStatus;

    @Schema(description = "Reject reason when REJECTED.")
    String rejectReason;
}
