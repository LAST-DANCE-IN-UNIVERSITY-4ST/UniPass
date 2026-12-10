package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.SubsidyCalcStatus;

/**
 * One month of free-ticket revenue: who rode free and who rode on a month pass, how far, the average priority month price, and the
 * resulting value per free rider and total, all whole numbers so the month can be rebuilt. The id is assigned by the code. One live
 * (not VOID) row per month; a recalculation marks the old row VOID first (UNI-99 Q11).
 * Source: V59 tblFreeTicketMonthlyCalc, docs/database/08-revenue-clearing.md §4.5.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFreeTicketMonthlyCalc")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FreeTicketMonthlyCalc extends BaseEntity {

    @Id
    @Column(name = "FreeTicketMonthlyCalcId", nullable = false, updatable = false)
    UUID freeTicketMonthlyCalcId;

    // First day of the month.
    @Column(name = "PeriodMonth", nullable = false)
    LocalDate periodMonth;

    @Column(name = "CohortDefinition", nullable = false, length = 40)
    String cohortDefinition;

    @Column(name = "TotalDistanceFreeM", nullable = false)
    Long totalDistanceFreeM;

    @Column(name = "TotalDistanceMonthPassM", nullable = false)
    Long totalDistanceMonthPassM;

    @Column(name = "MonthPassPersonsCount", nullable = false)
    Integer monthPassPersonsCount;

    @Column(name = "AvgDistanceFreeM", nullable = false)
    Long avgDistanceFreeM;

    @Column(name = "AvgDistanceMonthPassM", nullable = false)
    Long avgDistanceMonthPassM;

    @Column(name = "AvgPriorityMonthPriceVnd", nullable = false)
    Long avgPriorityMonthPriceVnd;

    // DT_free, rounded down to the VND (Q7).
    @Column(name = "ImputedValuePerTicketVnd", nullable = false)
    Long imputedValuePerTicketVnd;

    // Free riders with at least one finished free ride in the month (Q8).
    @Column(name = "ActiveFreeTicketsCount", nullable = false)
    Integer activeFreeTicketsCount;

    @Column(name = "TotalImputedRevenueVnd", nullable = false)
    Long totalImputedRevenueVnd;

    @Column(name = "FormulaVersion", nullable = false, length = 20)
    String formulaVersion;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 12)
    SubsidyCalcStatus status;

    @Column(name = "SettlementRunId")
    UUID settlementRunId;
}
