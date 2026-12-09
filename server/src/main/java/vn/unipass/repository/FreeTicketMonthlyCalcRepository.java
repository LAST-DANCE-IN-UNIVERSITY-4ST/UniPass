package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.FreeTicketMonthlyCalc;
import vn.unipass.enums.SubsidyCalcStatus;

@Repository
public interface FreeTicketMonthlyCalcRepository extends JpaRepository<FreeTicketMonthlyCalc, UUID> {

    /** The live (not VOID) calculations of a month: at most one (UX_tblFreeTicketMonthlyCalc_Month). */
    List<FreeTicketMonthlyCalc> findByPeriodMonthAndStatus(LocalDate periodMonth, SubsidyCalcStatus status);

    /** The calculations a run took, so voiding the run can void them. */
    List<FreeTicketMonthlyCalc> findBySettlementRunIdAndStatus(UUID settlementRunId, SubsidyCalcStatus status);
}
