package vn.unipass.repository;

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
}
