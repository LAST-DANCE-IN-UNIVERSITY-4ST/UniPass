package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;
import vn.unipass.enums.ApprovalDecision;

/**
 * One approval or rejection of a run version against one approval policy row. StepNo equals the policy row's step
 * (V20 FK_tblSettlementApproval_PolicyStep). Source: V11 and V20 tblSettlementApproval,
 * docs/database/08-revenue-clearing.md §4.12.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblSettlementApproval")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "SettlementApprovalId", nullable = false, updatable = false)
    Long settlementApprovalId;

    @Column(name = "SettlementRunId", nullable = false)
    UUID settlementRunId;

    // The policy row this decision satisfies (UNI-55 Q100b).
    @Column(name = "ApprovalPolicyId", nullable = false)
    Short approvalPolicyId;

    @Column(name = "StepNo", nullable = false)
    Short stepNo;

    // Only decisions on the run's current version count (08 §4.12 rule 6).
    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "Decision", nullable = false, length = 10)
    ApprovalDecision decision;

    @Column(name = "DecidedBy", nullable = false)
    UUID decidedBy;

    @Column(name = "DecidedAt", nullable = false)
    OffsetDateTime decidedAt;

    // Required when REJECTED (CK_tblSettlementApproval_RejectReason, UNI-55 Q84).
    @Column(name = "Comment", length = 500)
    String comment;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
