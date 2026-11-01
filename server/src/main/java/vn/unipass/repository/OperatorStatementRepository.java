package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.OperatorStatement;

@Repository
public interface OperatorStatementRepository extends JpaRepository<OperatorStatement, UUID> {

    // The statements of one run version (08 §4.10, UNI-66 Q11 (b)).
    List<OperatorStatement> findBySettlementRunIdAndRunVersionOrderByStatementNo(UUID settlementRunId, Short runVersion);

    // Statements for one organization in a run version (scoped view).
    List<OperatorStatement> findBySettlementRunIdAndOrganizationIdAndRunVersionOrderByStatementNo(UUID settlementRunId, Integer organizationId, Short runVersion);

    // All versions of statements for one organization in a run.
    List<OperatorStatement> findBySettlementRunIdAndOrganizationIdOrderByRunVersionDesc(UUID settlementRunId, Integer organizationId);
}
