package vn.unipass.dto.response.clearing;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import vn.unipass.enums.ApprovalDecision;

/**
 * Representation of one settlement approval or rejection record.
 * Source: docs/specs/kien/srs-08-bu-tru.md UP-CLR-06..08, 15, 16, 22, 27, 28; docs/database/08-revenue-clearing.md §4.12.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementApprovalResponse {

    @Schema(description = "Approval record ID.", example = "1")
    Long settlementApprovalId;

    @Schema(description = "Settlement run ID.")
    UUID settlementRunId;

    @Schema(description = "ID of the approval policy row that was satisfied.", example = "1")
    Short approvalPolicyId;

    @Schema(description = "Role the approval policy requires, for example CLEARING_APPROVER, REGULATOR_APPROVER or FINANCE_APPROVER. "
            + "Tells which authority of a step decided.", example = "FINANCE_APPROVER")
    String requiredRoleCode;
    @Schema(description = "Approval step/level number (1 or 2).", example = "1")
    Short stepNo;

    @Schema(description = "RunVersion of the settlement run when the decision was made.", example = "1")
    Short runVersion;

    @Schema(description = "Decision (APPROVED or REJECTED).", example = "APPROVED")
    ApprovalDecision decision;

    @Schema(description = "Account ID of the approver.")
    UUID decidedBy;

    @Schema(description = "Timestamp when the decision was made.")
    OffsetDateTime decidedAt;

    @Schema(description = "Optional notes or mandatory rejection reason.", example = "Phê duyệt bước 1 hoàn tất")
    String comment;

    @Schema(description = "Creation timestamp.")
    OffsetDateTime createdAt;
    @Schema(description = "Files the approver attached to this decision. Required for a rejection, optional for an approval.")
    List<StatementEvidenceResponse> evidenceFiles;
}

