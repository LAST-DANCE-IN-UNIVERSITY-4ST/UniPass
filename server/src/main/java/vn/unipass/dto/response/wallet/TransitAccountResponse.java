package vn.unipass.dto.response.wallet;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.TransitAccountStatus;
import vn.unipass.enums.TransitAccountType;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TransitAccountResponse {

    @Schema(description = "Id of the transit account.", example = "7c1d1a52-2b86-4e0e-9a38-0f4f6d9b2a11")
    UUID transitAccountId;
    @Schema(description = "Kind of account.", example = "STORED_VALUE")
    TransitAccountType accountType;
    @Schema(description = "ACTIVE can be used; SUSPENDED and CLOSED cannot.", example = "ACTIVE")
    TransitAccountStatus status;
}
