package vn.unipass.dto.request.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class DisputeStatementRequest {

    @NotBlank(message = "STATEMENT_DISPUTE_REASON_REQUIRED")
    @Size(max = 500, message = "STATEMENT_DISPUTE_REASON_REQUIRED")
    @Schema(description = "Required dispute reason from the operator accountant.", example = "Số lượt không khớp hệ thống nội bộ", requiredMode = Schema.RequiredMode.REQUIRED)
    String comment;
}

