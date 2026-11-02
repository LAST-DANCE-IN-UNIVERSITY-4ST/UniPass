package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.SettlementPeriodType;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementRunType;

/**
 * One settlement run of a period: totals, input hash, version and approval state. The id is assigned by the code
 * because the column has no default. Its version never goes down; while it awaits approval and once APPROVED only its
 * status, notes and audit columns change (V20 TRG_tblSettlementRun_Lock, UNI-64 Q2, Q13, Q14).
 * Source: V11 and V20 tblSettlementRun, docs/database/08-revenue-clearing.md §4.8.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblSettlementRun")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class SettlementRun extends BaseEntity {

    @Id
    @Column(name = "SettlementRunId", nullable = false, updatable = false)
    UUID settlementRunId;

    // CLR-<PeriodStart yyyyMMdd>-<seq> (srs-08 UP-CLR-23).
    @Column(name = "RunNo", nullable = false, length = 30)
    String runNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "RunType", nullable = false, length = 15)
    SettlementRunType runType;

    @Enumerated(EnumType.STRING)
    @Column(name = "PeriodType", nullable = false, length = 10)
    SettlementPeriodType periodType;

    @Column(name = "PeriodStart", nullable = false)
    LocalDate periodStart;

    @Column(name = "PeriodEnd", nullable = false)
    LocalDate periodEnd;

    // Grows by one on each recalculation before approval (08 §4.8).
    @Column(name = "RunVersion", nullable = false)
    Short runVersion;

    // Run this one adjusts; always empty in P0 (UNI-55 Q88).
    @Column(name = "AdjustsRunId")
    UUID adjustsRunId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 20)
    SettlementRunStatus status;

    // SHA-256 hex of the input PassAllocationId and RideId values (srs-08 UP-CLR-21).
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "InputDataHash", nullable = false, length = 64)
    String inputDataHash;

    @Column(name = "FormulaVersion", nullable = false, length = 20)
    String formulaVersion;

    @Column(name = "TotalGrossRevenueVnd", nullable = false)
    Long totalGrossRevenueVnd;

    // Always 0 in P0: no cash line (UNI-55 Q11).
    @Column(name = "TotalCashCollectedVnd", nullable = false)
    Long totalCashCollectedVnd;

    @Column(name = "TotalDeductionVnd", nullable = false)
    Long totalDeductionVnd;

    @Column(name = "TotalNetPayableVnd", nullable = false)
    Long totalNetPayableVnd;

    @Column(name = "TotalSubsidyVnd", nullable = false)
    Long totalSubsidyVnd;

    // The maker; cannot approve this run (V11 TRG_tblSettlementApproval_Maker).
    @Column(name = "CalculatedBy", nullable = false)
    UUID calculatedBy;

    @Column(name = "CalculatedAt")
    OffsetDateTime calculatedAt;

    @Column(name = "Notes", columnDefinition = "TEXT")
    String notes;
}
