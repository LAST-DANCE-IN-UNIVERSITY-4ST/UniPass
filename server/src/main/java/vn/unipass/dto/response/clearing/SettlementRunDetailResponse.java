package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Collections;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** A run with the statements and lines of its current version; both lists are empty while DRAFT (UNI-66 Q11 (b)). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementRunDetailResponse {

    SettlementRunSummaryResponse run;

    @Builder.Default
    List<OperatorStatementResponse> statements = Collections.emptyList();

    @Builder.Default
    List<SettlementLineResponse> lines = Collections.emptyList();

    @Schema(description = "True when the caller may void this run now: voiding is switched on, the caller holds SETTLEMENT:VOID "
            + "and the run is not VOID yet. The screen shows the Void action only when this is true.", example = "true")
    Boolean voidable;
}
