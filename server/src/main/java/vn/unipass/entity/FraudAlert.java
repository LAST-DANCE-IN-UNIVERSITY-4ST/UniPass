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

/** One fraud signal row. Source: docs/database/10-ai.md; srs-10b. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFraudAlert")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlert extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "FraudAlertId", nullable = false, updatable = false)
    UUID fraudAlertId;

    @Column(name = "ModelId", nullable = false)
    Integer modelId;

    @Column(name = "AlertType", nullable = false, length = 30)
    String alertType;

    @Column(name = "Severity", nullable = false, length = 10)
    String severity;

    @Column(name = "RiskScore", nullable = false)
    BigDecimal riskScore;

    @Column(name = "FareMediumId")
    UUID fareMediumId;

    @Column(name = "TransitAccountId")
    UUID transitAccountId;

    @Column(name = "PassengerId")
    UUID passengerId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "Explanation", nullable = false, columnDefinition = "jsonb")
    String explanation;

    @Column(name = "Status", nullable = false, length = 15)
    String status;

    @Column(name = "ReviewedBy")
    UUID reviewedBy;

    @Column(name = "ReviewedAt")
    OffsetDateTime reviewedAt;

    @Column(name = "ResolutionAction", length = 30)
    String resolutionAction;

    // tblTransportMode.ModeId of the model that raised the alert; null for an old alert with no evidence ride (V54, Q63).
    @Column(name = "ModeId")
    Short modeId;

    // Operator that handles the alert, from its newest PRIMARY evidence ride; null means only the REGULATOR sees it (V54, Q53, Q63).
    @Column(name = "OrganizationId")
    Integer organizationId;
}
