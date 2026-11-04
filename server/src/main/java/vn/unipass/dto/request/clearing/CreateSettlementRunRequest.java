package vn.unipass.dto.request.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** The request to open a monthly settlement run. P0 has only MONTHLY runs (srs-08 UP-CLR-24, Q86; UNI-66 Q7 (a)). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CreateSettlementRunRequest {

    @Schema(description = "Month of the run, yyyy-MM. The current month in Vietnam time (Asia/Ho_Chi_Minh) or an earlier one.",
            example = "2026-10", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "SETTLEMENT_PERIOD_INVALID")
    @Pattern(regexp = "\\d{4}-(0[1-9]|1[0-2])", message = "SETTLEMENT_PERIOD_INVALID")
    String periodMonth;
}
