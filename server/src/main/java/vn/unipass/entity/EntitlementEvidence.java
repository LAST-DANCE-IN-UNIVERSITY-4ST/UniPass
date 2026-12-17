package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Proof file for one passenger entitlement application. File bytes live in object storage.
 * Source: docs/database/03-passenger-identity-entitlement.md §4.6; UNI-102 Q3 b.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblEntitlementEvidence")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class EntitlementEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EvidenceId", nullable = false, updatable = false)
    Long evidenceId;

    @Column(name = "PassengerEntitlementId", nullable = false)
    UUID passengerEntitlementId;

    @Column(name = "DocumentType", nullable = false, length = 30)
    String documentType;

    @Column(name = "StorageKey", nullable = false, length = 300)
    String storageKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "Sha256", nullable = false, length = 64)
    String sha256;

    @Column(name = "UploadedAt", nullable = false)
    OffsetDateTime uploadedAt;

    @Column(name = "RetentionUntil")
    LocalDate retentionUntil;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;

    /** ACCEPTED or REJECTED by staff; null until reviewed (V58, UNI-97 SPECS §4.18 Q128). */
    @Column(name = "ReviewStatus", length = 10)
    String reviewStatus;

    /** The reviewer's note for this part when it was rejected (V58). */
    @Column(name = "RejectReason", length = 300)
    String rejectReason;
}
