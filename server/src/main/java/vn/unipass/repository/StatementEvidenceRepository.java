package vn.unipass.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.StatementEvidence;

@Repository
public interface StatementEvidenceRepository extends JpaRepository<StatementEvidence, Long> {

    List<StatementEvidence> findByOperatorStatementIdOrderByStatementEvidenceIdAsc(UUID operatorStatementId);

    long countByOperatorStatementId(UUID operatorStatementId);

    Optional<StatementEvidence> findByOperatorStatementIdAndStatementEvidenceId(UUID operatorStatementId, Long statementEvidenceId);

    // Files an approver uploaded for this run version and has not yet attached to a decision (UNI-73 Q4).
    List<StatementEvidence> findBySettlementRunIdAndRunVersionAndUploadedByAndSettlementApprovalIdIsNullOrderByStatementEvidenceIdAsc(
            UUID settlementRunId, Short runVersion, UUID uploadedBy);

    long countBySettlementRunIdAndRunVersionAndUploadedByAndSettlementApprovalIdIsNull(
            UUID settlementRunId, Short runVersion, UUID uploadedBy);

    // The files attached to decisions of a run (one query for the whole history).
    List<StatementEvidence> findBySettlementApprovalIdInOrderByStatementEvidenceIdAsc(Collection<Long> settlementApprovalIds);

    Optional<StatementEvidence> findBySettlementRunIdAndStatementEvidenceId(UUID settlementRunId, Long statementEvidenceId);
}
