package vn.unipass.dto.request.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Request payload when rejecting a settlement run.
 * Comment (rejection reason) is mandatory.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-22, Q84; docs/database/08-revenue-clearing.md §4.12.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RejectSettlementRunRequest {

    @NotBlank(message = "APPROVAL_REJECT_REASON_REQUIRED")
    @Size(max = 500, message = "APPROVAL_REJECT_REASON_REQUIRED")
    @Schema(description = "Required rejection reason (why the settlement run cannot be approved).",
            example = "Cần rà soát lại số liệu phân bổ tuyến buýt Transerco",
            requiredMode = Schema.RequiredMode.REQUIRED)
    String comment;
}

