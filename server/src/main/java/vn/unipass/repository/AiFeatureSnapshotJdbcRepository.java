package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Reads and writes tblAiFeatureSnapshot with JDBC (composite key with an identity column). Source: docs/database/10-ai.md §4.9; V52. */
@Repository
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AiFeatureSnapshotJdbcRepository {

    JdbcTemplate jdbcTemplate;

    /** Stores the features and score of one card for one model on one day; {@code featureVectorJson} is a JSON object. */
    public void insert(LocalDate businessDate, String subjectType, String subjectId, String featureVectorJson, int modelId, UUID createdBy) {
        jdbcTemplate.update(
                "insert into tblAiFeatureSnapshot (BusinessDate, SubjectType, SubjectId, FeatureVector, ModelId, CreatedBy, UpdatedBy) "
                        + "values (?, ?, ?, ?::jsonb, ?, ?, ?)",
                businessDate, subjectType, subjectId, featureVectorJson, modelId, createdBy, createdBy);
    }

    /** The newest feature vector stored for a card by any version of one model code (FRAUD_GUARD_BUS or FRAUD_GUARD_METRO). */
    public Optional<String> latestFeatureVector(String subjectId, String modelCode) {
        List<String> rows = jdbcTemplate.query(
                "select s.FeatureVector::text from tblAiFeatureSnapshot s join tblAiModelRegistry m on m.ModelId = s.ModelId "
                        + "where s.SubjectType = 'FARE_MEDIUM' and s.SubjectId = ? and m.ModelCode = ? "
                        + "order by s.CreatedAt desc limit 1",
                (rs, n) -> rs.getString(1), subjectId, modelCode);
        return rows.stream().findFirst();
    }

    /** Number of distinct days a model has scored cards, used as the days it has run in SHADOW (QG5). */
    public int distinctDaysScoredBy(int modelId) {
        Integer days = jdbcTemplate.queryForObject(
                "select count(distinct BusinessDate) from tblAiFeatureSnapshot where ModelId = ?", Integer.class, modelId);
        return days == null ? 0 : days;
    }
}
