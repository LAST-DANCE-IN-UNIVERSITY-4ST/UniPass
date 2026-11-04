package vn.unipass.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.OperatorStatement;
import vn.unipass.enums.OperatorStatementStatus;
import vn.unipass.enums.SettlementRunStatus;

@Repository
public interface OperatorStatementRepository extends JpaRepository<OperatorStatement, UUID> {

    // The statements of one run version (08 §4.10, UNI-66 Q11 (b)).
    List<OperatorStatement> findBySettlementRunIdAndRunVersionOrderByStatementNo(UUID settlementRunId, Short runVersion);

    // Statements for one organization in a run version (scoped view).
    List<OperatorStatement> findBySettlementRunIdAndOrganizationIdAndRunVersionOrderByStatementNo(UUID settlementRunId, Integer organizationId, Short runVersion);

    // DRAFT statements of the current version of runs in the given status, calculated at or before the cutoff:
    // the ones whose confirm window has closed (UNI-73 B4; QT §13.2 b).
    @Query("select s from OperatorStatement s, SettlementRun r "
            + "where s.settlementRunId = r.settlementRunId and s.runVersion = r.runVersion "
            + "and r.status = :runStatus and s.status = :status and r.calculatedAt <= :cutoff")
    List<OperatorStatement> findOverdue(
            @Param("runStatus") SettlementRunStatus runStatus,
            @Param("status") OperatorStatementStatus status,
            @Param("cutoff") OffsetDateTime cutoff);

    // Statements of one organization in the current version of runs in the given status (the operator's task list).
    @Query("select s from OperatorStatement s, SettlementRun r "
            + "where s.settlementRunId = r.settlementRunId and s.runVersion = r.runVersion "
            + "and r.status = :runStatus and s.status = :status and s.organizationId = :organizationId "
            + "order by r.periodStart desc, s.statementNo")
    List<OperatorStatement> findCurrent(
            @Param("runStatus") SettlementRunStatus runStatus,
            @Param("status") OperatorStatementStatus status,
            @Param("organizationId") Integer organizationId);

    // All versions of statements for one organization in a run.
    List<OperatorStatement> findBySettlementRunIdAndOrganizationIdOrderByRunVersionDesc(UUID settlementRunId, Integer organizationId);
}
