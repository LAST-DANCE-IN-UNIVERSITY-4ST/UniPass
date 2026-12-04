package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A trained LOGIT version of the journey-ranking model, with the weights each rank request carries. Source: SPECS 1.54, 1.55, 1.57; V52. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblJourneyModelVersion")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class JourneyModelVersion extends BaseEntity {

    @Id
    @Column(name = "VersionId", nullable = false, updatable = false, length = 40)
    String versionId;

    @Column(name = "VersionNo", nullable = false, updatable = false)
    int versionNo;

    @Column(name = "Algorithm", nullable = false, length = 10)
    String algorithm;

    @Column(name = "DisplayName", nullable = false, length = 120)
    String displayName;

    @Column(name = "Note", length = 500)
    String note;

    @Column(name = "DatasetId", length = 40)
    String datasetId;

    @Column(name = "DatasetName", length = 120)
    String datasetName;

    @Column(name = "FromDate")
    LocalDate fromDate;

    @Column(name = "ToDate")
    LocalDate toDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "CardJson", nullable = false, columnDefinition = "jsonb")
    String cardJson;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ModelJson", nullable = false, columnDefinition = "jsonb")
    String modelJson;

    @Column(name = "TrainedAt", nullable = false)
    OffsetDateTime trainedAt;

    @Column(name = "TrainedBy")
    UUID trainedBy;

    @Column(name = "IsActive", nullable = false)
    boolean active;
}
