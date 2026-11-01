package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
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

    @Schema(description = "DRAFT until the operator's accountant confirms or disputes it.", example = "DRAFT")
    OperatorStatementStatus status;

    @Schema(description = "The operator's accountant who confirmed or disputed.")
    UUID confirmedBy;

    @Schema(description = "Timestamp when confirmed or disputed.")
    java.time.OffsetDateTime confirmedAt;

    @Schema(description = "Comment or dispute reason from the operator.", example = "Số lượt không khớp hệ thống nội bộ")
    String confirmComment;
}
