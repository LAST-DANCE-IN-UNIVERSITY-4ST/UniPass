package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.OperatorStatementStatus;

/** The statement of one operator in the current run version. Source: docs/database/08-revenue-clearing.md §4.10; UNI-66 Q11 (b). */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OperatorStatementResponse {

    UUID operatorStatementId;

    @Schema(description = "The settlement run this statement belongs to (for the run's progress and version comparison).")
    UUID settlementRunId;

    @Schema(description = "Statement number <RunNo>-<organization code>-V<version>.", example = "CLR-20261001-001-TRANSERCO-V1")
    String statementNo;

    @Schema(example = "1")
    Short runVersion;

    Integer organizationId;

    @Schema(example = "TRANSERCO")
    String organizationCode;

    String organizationName;

    @Schema(description = "Sum of the organization's CR lines, in VND, an integer.", example = "83415")
    Long grossRevenueVnd;

    @Schema(description = "State subsidy, in VND, an integer. Always 0 in this release.", example = "0")
    Long subsidyRevenueVnd;

    @Schema(description = "Cash the operator kept, in VND, an integer. Always 0 in this release.", example = "0")
    Long cashCollectedVnd;

    @Schema(description = "Deductions, in VND, an integer. Always 0 in this release.", example = "0")
    Long deductionVnd;

    @Schema(description = "Gross + subsidy - cash - deductions, in VND, an integer.", example = "83415")
    Long netPayableVnd;

    @Schema(description = "Revenue of single rides in this version, in VND, an integer.", example = "0")
    Long singleRideRevenueVnd;

    @Schema(description = "Revenue of day-pass tickets (product duration DAY), in VND, an integer.", example = "0")
    Long dayPassRevenueVnd;

    @Schema(description = "Revenue of week-pass tickets (product duration WEEK), in VND, an integer.", example = "0")
    Long weekPassRevenueVnd;

    @Schema(description = "Revenue of month-pass tickets (product duration MONTH), in VND, an integer.", example = "209924")
    Long monthPassRevenueVnd;

    @Schema(description = "State-paid revenue of free riders: the free-card subsidy plus the Ring 1 subsidy, in VND, an integer.",
            example = "0")
    Long freeRevenueVnd;

    @Schema(description = "The five revenue columns added up (single ride + day + week + month + free), in VND, an integer. "
            + "Adjustments, deductions and cash are not part of it, so it can differ from netPayableVnd.", example = "209924")
    Long totalRevenueVnd;

    @Schema(description = "DRAFT until the operator's accountant confirms or disputes it.", example = "DRAFT")
    OperatorStatementStatus status;

    @Schema(description = "The operator's accountant who confirmed or disputed.")
    UUID confirmedBy;

    @Schema(description = "Timestamp when confirmed or disputed.")
    OffsetDateTime confirmedAt;

    @Schema(description = "Comment or dispute reason from the operator.", example = "Số lượt không khớp hệ thống nội bộ")
    String confirmComment;

    @Schema(description = "When the operator must answer by: the run's calculation time plus the configured days. Empty for a "
            + "statement of an earlier run version. The client counts down to it while the status is DRAFT.")
    OffsetDateTime confirmDeadlineAt;

    @Schema(description = "True when the statement is AUTO_CONFIRMED: the operator left it unanswered past the deadline and the "
            + "system confirmed it.", example = "false")
    boolean autoConfirmed;
}
