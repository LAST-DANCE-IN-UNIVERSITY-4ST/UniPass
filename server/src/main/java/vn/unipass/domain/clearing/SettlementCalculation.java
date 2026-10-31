package vn.unipass.domain.clearing;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import vn.unipass.enums.RevenueClass;

/**
 * What one run calculation writes: the CR lines, the figures of every settlement party, the run totals, and the inputs the
 * run took (allocations to mark, ids to hash). Source: srs-08 UP-CLR-02, 11, 12, 18, 21, 25; UNI-66 Q8.
 */
public record SettlementCalculation(List<LineDraft> lines, List<StatementFigures> statements, long totalGrossRevenueVnd,
        long totalSubsidyVnd, long totalCashCollectedVnd, long totalDeductionVnd, long totalNetPayableVnd,
        Set<UUID> acceptedAllocationIds, Set<Long> rideIds) {

    public SettlementCalculation {
        lines = List.copyOf(lines);
        statements = List.copyOf(statements);
        acceptedAllocationIds = Set.copyOf(acceptedAllocationIds);
        rideIds = Set.copyOf(rideIds);
    }

    /** One CR line of passenger fare: PASS_PRORATA carries its allocation, SINGLE_RIDE its business date (08 §4.9). */
    public record LineDraft(int organizationId, int routeId, RevenueClass revenueClass, long amountVnd,
            UUID sourcePassAllocationId, LocalDate sourceRideBusinessDate) {
    }

    /** The five figures of one party's statement (08 §4.10). */
    public record StatementFigures(SettlementParty party, long grossRevenueVnd, long subsidyRevenueVnd,
            long cashCollectedVnd, long deductionVnd, long netPayableVnd) {
    }
}
