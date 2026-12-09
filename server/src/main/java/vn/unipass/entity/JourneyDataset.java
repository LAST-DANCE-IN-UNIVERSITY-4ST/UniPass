package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A dataset of journey-suggestion queries (REAL, SIMULATED or UPLOADED). Source: .vibe/UNI-91 SPECS 1.53, 1.57; V52. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblJourneyDataset")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class JourneyDataset extends BaseEntity {

    @Id
    @Column(name = "DatasetId", nullable = false, updatable = false, length = 40)
    String datasetId;

    @Column(name = "DatasetName", nullable = false, length = 120)
    String datasetName;

    @Column(name = "Source", nullable = false, length = 12)
    String source;

    @Column(name = "Note", length = 500)
    String note;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "CardJson", columnDefinition = "jsonb")
    String cardJson;
}
