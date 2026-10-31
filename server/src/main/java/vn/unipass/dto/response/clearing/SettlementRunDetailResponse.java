package vn.unipass.dto.response.clearing;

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
}
