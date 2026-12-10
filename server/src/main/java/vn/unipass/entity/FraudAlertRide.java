package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * One ride that is evidence for a fraud alert. Alert to ride only; no money table points back (UP-AI-05).
 * Source: docs/database/10-ai.md §4.4; V52; .vibe/UNI-97/SPECS.md Q33 (a).
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFraudAlertRide")
@IdClass(FraudAlertRideId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FraudAlertRide extends BaseEntity {

    @Id
    @Column(name = "FraudAlertId", nullable = false, updatable = false)
    UUID fraudAlertId;

    @Id
    @Column(name = "RideId", nullable = false, updatable = false)
    Long rideId;

    @Id
    @Column(name = "RideBusinessDate", nullable = false, updatable = false)
    LocalDate rideBusinessDate;

    @Column(name = "RoleInAlert", nullable = false, length = 20)
    String roleInAlert;
}
