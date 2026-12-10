package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * Training label of one card: simulated, from a staff decision on an alert, or from a random sample. A random sample waits with a
 * null label until staff label it (Q35). Source: V52; .vibe/UNI-97/SPECS.md Q33 (a), Q35.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblAiLabel")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AiLabel extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "LabelId", nullable = false, updatable = false)
    Long labelId;

    @Column(name = "SubjectType", nullable = false, length = 20)
    String subjectType;

    @Column(name = "SubjectId", nullable = false, length = 40)
    String subjectId;

    @Column(name = "Label")
    Short label;

    @Column(name = "LabelSource", nullable = false, length = 20)
    String labelSource;

    @Column(name = "FraudAlertId")
    UUID fraudAlertId;

    @Column(name = "LabeledBy")
    UUID labeledBy;

    @Column(name = "LabeledAt")
    OffsetDateTime labeledAt;

    // tblTransportMode.ModeId the label trains; null for a label before V54, which trains no new model (Q68).
    @Column(name = "ModeId")
    Short modeId;
}
