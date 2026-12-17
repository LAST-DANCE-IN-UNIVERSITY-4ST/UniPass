package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

/**
 * One time a passenger agreed to a policy (PRIVACY before a CCCD or entitlement upload).
 * Source: docs/database/03-passenger-identity-entitlement.md §4.7; UNI-97 (P0 on 04/12/2026).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassengerConsent")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ConsentId", nullable = false, updatable = false)
    Long consentId;

    @Column(name = "PassengerId", nullable = false, updatable = false)
    UUID passengerId;

    @Column(name = "ConsentCode", nullable = false, length = 30)
    String consentCode;

    @Column(name = "ConsentVersion", nullable = false, length = 10)
    String consentVersion;

    @Column(name = "GrantedAt", nullable = false)
    OffsetDateTime grantedAt;

    @Column(name = "WithdrawnAt")
    OffsetDateTime withdrawnAt;

    /** Set when the row is deleted softly; null while it is live. */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
