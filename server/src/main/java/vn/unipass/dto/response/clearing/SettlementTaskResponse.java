package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementTaskType;

/**
 * One piece of work waiting for the caller. The list is by the caller's permissions; nothing is sent to anyone.
 * Source: docs/report/quy-trinh-nghiep-vu-ky-duyet-sao-ke.md §13.1 mục 6, §8; .vibe/UNI-73/SPECS.md B19.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementTaskResponse {

    @Schema(description = "What the caller has to do.", example = "CONFIRM_STATEMENT")
    SettlementTaskType taskType;

    @Schema(description = "Settlement run ID.")
    UUID settlementRunId;

    @Schema(description = "Run number CLR-<first day yyyyMMdd>-<3-digit counter>.", example = "CLR-20261001-001")
    String runNo;

    @Schema(description = "First day of the settlement month.", example = "2026-10-01")
    LocalDate periodStart;

    @Schema(description = "Current run version.", example = "1")
    Short runVersion;

    @Schema(description = "Current run status.", example = "CALCULATED")
    SettlementRunStatus runStatus;

    @Schema(description = "The statement to answer. Only for CONFIRM_STATEMENT.")
    UUID operatorStatementId;

    @Schema(description = "Statement number <RunNo>-<organization code>-V<version>. Only for CONFIRM_STATEMENT.", example = "CLR-20261001-001-TRANSERCO-V1")
    String statementNo;

    @Schema(description = "Answer by this time or the statement is auto-confirmed. Only for CONFIRM_STATEMENT.")
    OffsetDateTime confirmDeadlineAt;

    @Schema(description = "Statements of the run that the system auto-confirmed. For SUBMIT and APPROVE_RUN, so the approver sees them.")
    List<String> autoConfirmedStatementNos;
}
