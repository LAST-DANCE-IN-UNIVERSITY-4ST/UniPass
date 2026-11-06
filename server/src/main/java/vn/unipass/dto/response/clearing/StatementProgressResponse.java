package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.ApprovalDecision;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementRunStatus;

/**
 * Raw facts of a run's current progress for the statement screen; the client draws the steps from them.
 * Source: docs/database/08-revenue-clearing.md §4.8, §4.10, §4.12; UNI-78 SPECS Q8 to Q10.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class StatementProgressResponse {

    @Schema(description = "Current version of the run.", example = "2")
    Short runVersion;

    @Schema(description = "Current status of the run.", example = "CALCULATED")
    SettlementRunStatus runStatus;

    @Schema(description = "When the run was created.")
    OffsetDateTime createdAt;

    @Schema(description = "When the current version was calculated. Empty while DRAFT.")
    OffsetDateTime calculatedAt;

    @Schema(description = "True when the run carries a state subsidy, so the second approval level has two parties.", example = "false")
    boolean hasSubsidy;

    @Schema(description = "Statements of the current version. An operator accountant gets only the own organization's.")
    @Builder.Default
    List<ProgressStatement> statements = Collections.emptyList();

    @Schema(description = "Approval decisions of the current version. Always empty for an operator accountant.")
    @Builder.Default
    List<ProgressApproval> approvals = Collections.emptyList();

    /** One statement's answer state in the progress bar. */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ProgressStatement {

        @Schema(example = "TRANSERCO")
        String organizationCode;

        String organizationName;

        @Schema(example = "DRAFT")
        OperatorStatementStatus status;

        @Schema(description = "When the operator confirmed or disputed.")
        OffsetDateTime confirmedAt;
    }

    /** One approval decision in the progress bar. */
    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @FieldDefaults(level = AccessLevel.PRIVATE)
    public static class ProgressApproval {

        @Schema(description = "Approval level, 1 or 2.", example = "1")
        Short stepNo;

        @Schema(example = "APPROVED")
        ApprovalDecision decision;

        OffsetDateTime decidedAt;
    }
}
