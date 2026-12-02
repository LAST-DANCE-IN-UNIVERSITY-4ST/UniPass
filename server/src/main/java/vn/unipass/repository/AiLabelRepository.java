package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.AiLabel;

@Repository
public interface AiLabelRepository extends JpaRepository<AiLabel, Long> {

    Optional<AiLabel> findByFraudAlertIdAndLabelSource(UUID fraudAlertId, String labelSource);

    List<AiLabel> findByLabelSourceAndLabelIsNullOrderByCreatedAtAsc(String labelSource);

    long countByLabelSource(String labelSource);

    long countByLabelSourceAndLabel(String labelSource, Short label);

    List<AiLabel> findByLabelIsNotNullOrderByLabelIdAsc();

    @Query("select count(l) from AiLabel l where l.labelSource in ('ALERT_REVIEW', 'RANDOM_SAMPLE') and l.label is not null and l.labeledAt > :since")
    long countStaffLabelsSince(java.time.OffsetDateTime since);

    @Query("select l.subjectId from AiLabel l where l.labelSource = 'SIMULATED'")
    List<String> findSimulatedSubjectIds();
}
