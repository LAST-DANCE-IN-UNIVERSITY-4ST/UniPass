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

    // Labels are kept per transport mode (SPECS Q68): every query below filters on ModeId.
    List<AiLabel> findByLabelSourceAndModeIdAndLabelIsNullOrderByCreatedAtAsc(String labelSource, Short modeId);

    long countByLabelSourceAndModeId(String labelSource, Short modeId);

    long countByLabelSourceAndModeIdAndLabel(String labelSource, Short modeId, Short label);

    List<AiLabel> findByModeIdAndLabelIsNotNullOrderByLabelIdAsc(Short modeId);

    @Query("select count(l) from AiLabel l where l.modeId = :modeId and l.labelSource in ('ALERT_REVIEW', 'RANDOM_SAMPLE') and l.label is not null and l.labeledAt > :since")
    long countStaffLabelsSince(Short modeId, java.time.OffsetDateTime since);

    @Query("select l.subjectId from AiLabel l where l.labelSource = 'SIMULATED' and l.modeId = :modeId")
    List<String> findSimulatedSubjectIds(Short modeId);
}
