package vn.unipass.dto.response.identity;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.IdentityVerifiedMethod;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "One identity application row for the caller's history.")
public class PassengerIdentityApplicationResponse {

    @Schema(description = "PassengerIdentityId.")
    Long passengerIdentityId;

    @Schema(description = "Identity type (demo: CCCD).")
    IdentityType identityType;

    @Schema(description = "Last 4 digits of ID number.")
    String idNumberLast4;

    @Schema(description = "Review status.")
    IdentityReviewStatus reviewStatus;

    @Schema(description = "Reject reason when REJECTED.")
    String rejectReason;

    @Schema(description = "True when the CCCD front photo key is stored.")
    boolean hasPhotoFront;

    @Schema(description = "True when the CCCD back photo key is stored.")
    boolean hasPhotoBack;

    @Schema(description = "VerifiedAt when approved.")
    OffsetDateTime verifiedAt;

    @Schema(description = "VerifiedMethod when approved.")
    IdentityVerifiedMethod verifiedMethod;

    @Schema(description = "CreatedAt of the identity row.")
    OffsetDateTime createdAt;
}
