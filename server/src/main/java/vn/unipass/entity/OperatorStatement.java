package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.OperatorStatementStatus;

/**
 * The statement of one operator for one run version, confirmed or disputed by the operator's accountant. The id is
 * assigned by the code. Its figures never change once written; only the status and the confirmation columns do, and a
 * wrong figure is recalculated as a new run version. An earlier version only becomes SUPERSEDED; no statement is added
 * or deleted while the run awaits approval (V20 TRG_tblOperatorStatement_Lock, UNI-64 Q2, Q3, Q14, Q18).
 * Source: V11 and V20 tblOperatorStatement, docs/database/08-revenue-clearing.md §4.10.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblOperatorStatement")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OperatorStatement extends BaseEntity {

    @Id
    @Column(name = "OperatorStatementId", nullable = false, updatable = false)
    UUID operatorStatementId;

    @Column(name = "SettlementRunId", nullable = false)
    UUID settlementRunId;

    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    // <RunNo>-<OrganizationCode>-V<RunVersion> (srs-08 UP-CLR-23); varchar(60) since UNI-64 Q4.
    @Column(name = "StatementNo", nullable = false, length = 60)
    String statementNo;

    @Column(name = "GrossRevenueVnd", nullable = false)
    Long grossRevenueVnd;

    @Column(name = "SubsidyRevenueVnd", nullable = false)
    Long subsidyRevenueVnd;

    // Always 0 in P0: no cash line (UNI-55 Q11).
    @Column(name = "CashCollectedVnd", nullable = false)
    Long cashCollectedVnd;

    @Column(name = "DeductionVnd", nullable = false)
    Long deductionVnd;

    // Gross + Subsidy − CashCollected − Deduction; may be negative (CK_tblOperatorStatement_Net).
    @Column(name = "NetPayableVnd", nullable = false)
    Long netPayableVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 20)
    OperatorStatementStatus status;

    // The operator's accountant who confirmed or disputed (Q16).
    @Column(name = "ConfirmedBy")
    UUID confirmedBy;

    @Column(name = "ConfirmedAt")
    OffsetDateTime confirmedAt;

    // Required when DISPUTED (CK_tblOperatorStatement_DisputeReason).
    @Column(name = "ConfirmComment", length = 500)
    String confirmComment;
}
