package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementDetailResponse {

    @Schema(description = "Statement header and figures.")
    OperatorStatementResponse statement;

    @Schema(description = "Route-by-route volume and allocation breakdown (srs-08 UP-CLR-19).")
    List<StatementRouteItemResponse> routeItems;

    @Schema(description = "Boardings, distance and money per route, over all the revenue lines of the operator (UNI-99-ui Q11).")
    List<StatementRouteTotalResponse> routeTotals;

    @Schema(description = "Attached dispute evidence files (srs-08 UP-CLR-29).")
    List<StatementEvidenceResponse> evidenceFiles;

    @Schema(description = "Detailed settlement lines for this operator statement.")
    List<SettlementLineResponse> lines;

    @Schema(description = "Current progress of the run this statement belongs to, the same for every version of the statement.")
    StatementProgressResponse progress;
}

