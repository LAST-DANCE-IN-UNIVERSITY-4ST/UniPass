package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementLine;

@Repository
public interface SettlementLineRepository extends JpaRepository<SettlementLine, Long> {

    // The lines of one run version in the order they were written (08 §4.9, UNI-66 Q11 (b)).
    List<SettlementLine> findBySettlementRunIdAndRunVersionOrderBySettlementLineId(UUID settlementRunId, Short runVersion);

    /** One grouped sum of credit lines: the operator, the revenue class, the duration unit of the ticket product and the VND total. */
    interface RevenueByUnitRow {
        Integer getOrganizationId();

        String getRevenueClass();

        String getDurationUnit();

        Long getSumVnd();
    }

    // Credit lines of the five revenue classes of one run version, summed per operator, revenue class and ticket product duration; the
    // product is reached through the pass allocation of a pass line (08 §4.9, §4.3; UNI-99-ui SPECS Q4, Q5).
    @Query(value = """
            select l.OrganizationId as "organizationId", l.RevenueClass as "revenueClass", p.DurationUnit as "durationUnit",
                   sum(l.AmountVnd) as "sumVnd"
            from tblSettlementLine l
            left join tblPassAllocation a on a.PassAllocationId = l.SourcePassAllocationId
            left join tblPassengerTicket t on t.PassengerTicketId = a.PassengerTicketId
            left join tblTicketProduct p on p.TicketProductId = t.TicketProductId
            where l.SettlementRunId = :runId and l.RunVersion = :runVersion and l.Direction = 'CR'
              and l.RevenueClass in ('SINGLE_RIDE', 'PASS_DIRECT', 'PASS_PRORATA', 'FREE_IMPUTED', 'RING1_SUBSIDY')
            group by l.OrganizationId, l.RevenueClass, p.DurationUnit
            """, nativeQuery = true)
    List<RevenueByUnitRow> sumRevenueByOrganization(@Param("runId") UUID settlementRunId, @Param("runVersion") Short runVersion);

    // Lines of one organization in one run version, for an operator accountant (UNI-73 B25).
    List<SettlementLine> findBySettlementRunIdAndRunVersionAndOrganizationIdOrderBySettlementLineId(UUID settlementRunId,
            Short runVersion, Integer organizationId);
}
