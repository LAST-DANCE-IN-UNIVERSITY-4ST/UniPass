package vn.unipass.dto.request.entitlement;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Schema(description = "Reject a pending entitlement application, part by part (UNI-102 Q8 b; UNI-97 SPECS §4.18).")
public class RejectEntitlementRequest {

    @Size(max = 300)
    @Schema(description = "One reason for the whole application. Used only when parts is empty (older clients).", example = "Ảnh thẻ sinh viên không rõ")
    String rejectReason;

    @Valid
    @Size(max = 3)
    @Schema(description = "The parts staff found wrong (IDENTITY, PROOF, FACE), each with its note. Parts not listed passed.")
    List<RejectPart> parts;
}
