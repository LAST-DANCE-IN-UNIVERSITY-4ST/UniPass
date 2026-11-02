package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.StatementEvidence;

@Repository
public interface StatementEvidenceRepository extends JpaRepository<StatementEvidence, Long> {
}
