package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.RiderClass;
import vn.unipass.enums.TicketRecommendationStatus;

/** One ticket-saving suggestion for an account, read-only to every money table (UP-AI-01, UP-AI-05). Source: V12, V21. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTicketRecommendation")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketRecommendation extends BaseEntity {

    @Id
    @Column(name = "RecommendationId", nullable = false, updatable = false)
    UUID recommendationId;

    @Column(name = "TransitAccountId", nullable = false)
    UUID transitAccountId;

    @Column(name = "PassengerId")
    UUID passengerId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ModelId", nullable = false)
    AiModelRegistry model;

    @Column(name = "ObservationStart", nullable = false)
    LocalDate observationStart;

    @Column(name = "ObservationEnd", nullable = false)
    LocalDate observationEnd;

    @Column(name = "BaselineCostVnd", nullable = false)
    Long baselineCostVnd;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "CandidateCosts", nullable = false)
    String candidateCosts;

    @Column(name = "RecommendedProductId", nullable = false)
    Integer recommendedProductId;

    @Enumerated(EnumType.STRING)
    @Column(name = "RecommendedRiderClass", nullable = false, length = 10)
    RiderClass recommendedRiderClass;

    @Column(name = "EstimatedSavingVnd", nullable = false)
    Long estimatedSavingVnd;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "Explanation", nullable = false)
    String explanation;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 12)
    TicketRecommendationStatus status;

    @Column(name = "ValidUntil", nullable = false)
    OffsetDateTime validUntil;

    @Column(name = "GeneratedAt", nullable = false)
    OffsetDateTime generatedAt;
}
