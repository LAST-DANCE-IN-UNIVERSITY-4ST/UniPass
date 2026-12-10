package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.SubsidyCalcStatus;

/**
 * One month of the Ring 1 waiver paid by the city budget: finished waived bus rides, their metres and electronic fare, and how many
 * rides were left out because the rider never tapped out. One live (not VOID) row per month; a recalculation marks the old row VOID
 * first. Source: V59 tblRing1SubsidyCalc; UNI-99 SPECS Q3a, Q3b; NQ 68/2026/NQ-HĐND Điều 8 khoản 1.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRing1SubsidyCalc")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Ring1SubsidyCalc extends BaseEntity {

    @Id
    @Column(name = "Ring1SubsidyCalcId", nullable = false, updatable = false)
    UUID ring1SubsidyCalcId;

    // First day of the month.
    @Column(name = "PeriodMonth", nullable = false)
    LocalDate periodMonth;

    @Column(name = "RidesCount", nullable = false)
    Integer ridesCount;

    @Column(name = "TotalDistanceM", nullable = false)
    Long totalDistanceM;

    @Column(name = "TotalSubsidyVnd", nullable = false)
    Long totalSubsidyVnd;

    // Ring 1 boardings still OPEN at the time of the calculation: paid 0 and listed for reconciliation (Q3a, Q3b-2).
    @Column(name = "OpenRidesExcludedCount", nullable = false)
    Integer openRidesExcludedCount;

    @Column(name = "FormulaVersion", nullable = false, length = 20)
    String formulaVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 12)
    SubsidyCalcStatus status;

    @Column(name = "SettlementRunId")
    UUID settlementRunId;
}
