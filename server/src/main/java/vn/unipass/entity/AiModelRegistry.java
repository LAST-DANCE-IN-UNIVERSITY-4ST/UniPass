package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One registered AI model or rule, read only (seeded by migration). Source: V21, docs/database/10-ai.md §4.1. */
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
}
