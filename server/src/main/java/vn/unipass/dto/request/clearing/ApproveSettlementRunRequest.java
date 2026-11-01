package vn.unipass.dto.request.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * Request payload when approving a settlement run.
 * Comment is optional.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-27; docs/database/08-revenue-clearing.md §4.12.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApproveSettlementRunRequest {

    @Size(max = 500, message = "Ghi chú phê duyệt tối đa 500 ký tự")
    @Schema(description = "Optional approval notes or justification.", example = "Đã đối chiếu khớp dữ liệu liên ngành")
    String comment;
}

