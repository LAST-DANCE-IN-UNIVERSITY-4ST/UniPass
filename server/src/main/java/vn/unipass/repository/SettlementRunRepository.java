package vn.unipass.repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementRun;
import vn.unipass.enums.SettlementPeriodType;
import vn.unipass.enums.SettlementRunStatus;
import vn.unipass.enums.SettlementRunType;

@Repository
public interface SettlementRunRepository extends JpaRepository<SettlementRun, UUID> {

    // Locks the run until the transaction ends, so two calculations of one run never both pass the DRAFT check (UNI-66 §2.1).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from SettlementRun r where r.settlementRunId = :settlementRunId")
    Optional<SettlementRun> findForUpdate(@Param("settlementRunId") UUID settlementRunId);

    // One REGULAR run that is not VOID per period (srs-08 UP-CLR-17).
    boolean existsByRunTypeAndPeriodTypeAndPeriodStartAndStatusNot(SettlementRunType runType, SettlementPeriodType periodType,
            LocalDate periodStart, SettlementRunStatus status);

    // An adjustment run that still counts (not VOID) and points back at this run blocks voiding it (UNI-88 Q12).
    boolean existsByAdjustsRunIdAndStatusNot(UUID adjustsRunId, SettlementRunStatus status);

    // Runs already numbered for this first day, of any type and status (UNI-66 Q7 (d)).
    long countByPeriodStart(LocalDate periodStart);

    // Runs in any of the given statuses, latest period first: the base of the task list (UNI-73 B19).
    List<SettlementRun> findByStatusInOrderByPeriodStartDesc(Collection<SettlementRunStatus> statuses);

    // Runs with the latest period first, for the maker's list (UNI-66 Q11 (a)).
    Page<SettlementRun> findAllByOrderByPeriodStartDescCreatedAtDesc(Pageable pageable);

    // Runs that have a statement of the organization, latest period first: the list of an operator accountant (UNI-73 B25, Q19).
    @Query("select r from SettlementRun r where exists (select 1 from OperatorStatement s "
            + "where s.settlementRunId = r.settlementRunId and s.organizationId = :organizationId) "
            + "order by r.periodStart desc, r.createdAt desc")
    Page<SettlementRun> findOfOrganization(@Param("organizationId") Integer organizationId, Pageable pageable);
}
