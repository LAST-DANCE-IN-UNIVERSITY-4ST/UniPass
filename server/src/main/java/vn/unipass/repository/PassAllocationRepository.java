package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PassAllocation;
import vn.unipass.enums.PassAllocationStatus;

@Repository
public interface PassAllocationRepository extends JpaRepository<PassAllocation, UUID> {

    /** True when this window already has a non-VOID allocation, mirroring UX_tblPassAllocation_Window (V11). */
    boolean existsByPassengerTicketIdAndWindowStartAndWindowEndAndStatusNot(UUID passengerTicketId, LocalDate windowStart,
            LocalDate windowEnd, PassAllocationStatus excludedStatus);

    /**
     * Allocations a settlement period should read: WindowEnd in the period and not yet INCLUDED_IN_SETTLEMENT, or already
     * INCLUDED_IN_SETTLEMENT by this same run (recomputing the same period). Never VOID — a cancelled allocation is not
     * money to pay anyone (Q81, 00-danh-gia-va-pham-vi.md:194; review R1).
     */
    @Query("select p from PassAllocation p where p.windowEnd between :periodStart and :periodEnd and p.status <> :voidStatus "
            + "and (p.status <> :includedStatus or p.settlementRunId = :settlementRunId)")
    List<PassAllocation> findForPeriod(@Param("periodStart") LocalDate periodStart, @Param("periodEnd") LocalDate periodEnd,
            @Param("includedStatus") PassAllocationStatus includedStatus, @Param("voidStatus") PassAllocationStatus voidStatus,
            @Param("settlementRunId") UUID settlementRunId);
}
