package vn.unipass.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * One registered AI model or rule. UNI-37 seeded it read only; UNI-97 writes AI Guard versions here (train, retrain, shadow, promote).
 * Source: V21, V52, docs/database/10-ai.md §4.1; .vibe/UNI-97/SPECS.md Q33 (a).
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblAiModelRegistry")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AiModelRegistry extends BaseEntity {

    @Id
    @Column(name = "ModelId", nullable = false, updatable = false)
    Integer modelId;

    @Column(name = "ModelCode", nullable = false, length = 40)
    String modelCode;

    @Column(name = "ModelVersion", nullable = false, length = 20)
    String modelVersion;

    @Column(name = "ModelPurpose", nullable = false, length = 30)
    String modelPurpose;

    @Column(name = "Algorithm", nullable = false, length = 40)
    String algorithm;

    @Column(name = "ArtifactUri", length = 300)
    String artifactUri;

    @Column(name = "Status", nullable = false, length = 12)
    String status;

    @Column(name = "ActivatedAt")
    OffsetDateTime activatedAt;

    @Column(name = "RetiredAt")
    OffsetDateTime retiredAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "Metrics", columnDefinition = "jsonb")
    String metrics;

    @Column(name = "TrainType", length = 10)
    String trainType;

    @Column(name = "ParentModelId")
    Integer parentModelId;

    @Column(name = "TrainedBy")
    UUID trainedBy;

    @Column(name = "ApprovedBy")
    UUID approvedBy;

    @Column(name = "ApprovedAt")
    OffsetDateTime approvedAt;

    // char(64) in V52: the CHAR type code keeps schema validation (ddl-auto=validate) satisfied.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "ArtifactSha256", length = 64)
    String artifactSha256;

    @Column(name = "ScoreType", length = 20)
    String scoreType;

    @Column(name = "Threshold", precision = 7, scale = 6)
    BigDecimal threshold;
}
