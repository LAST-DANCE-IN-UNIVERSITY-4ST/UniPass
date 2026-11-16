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
import vn.unipass.enums.IdentityReviewStatus;
import vn.unipass.enums.IdentityType;
import vn.unipass.enums.IdentityVerifiedMethod;

/**
 * One identity document for a passenger, including optional counter-review photo.
 * Source: docs/database/03 §4.2; UNI-103 Q1 a.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassengerIdentity")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerIdentity extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PassengerIdentityId", nullable = false, updatable = false)
    Long passengerIdentityId;

    @Column(name = "PassengerId", nullable = false)
    UUID passengerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "IdentityType", nullable = false, length = 12)
    IdentityType identityType;

    @Column(name = "IdNumberHash", nullable = false)
    byte[] idNumberHash;

    @Column(name = "IdNumberEnc", nullable = false)
    byte[] idNumberEnc;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "IdNumberLast4", nullable = false, length = 4)
    String idNumberLast4;

    @Column(name = "IssuedDate")
    LocalDate issuedDate;

    @Column(name = "ExpiryDate")
    LocalDate expiryDate;

    /** Name, date of birth and place of origin the server read from the ID photos; the proof of a fare concession is checked against them. */
    @Column(name = "IdFullName", length = 150)
    String idFullName;

    @Column(name = "IdDateOfBirth")
    LocalDate idDateOfBirth;

    @Column(name = "IdPlaceOfOrigin", length = 200)
    String idPlaceOfOrigin;

    @Column(name = "VerifiedAt")
    OffsetDateTime verifiedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "VerifiedMethod", length = 15)
    IdentityVerifiedMethod verifiedMethod;

    @Column(name = "VerifiedBy")
    UUID verifiedBy;

    @Column(name = "IsPrimary", nullable = false)
    boolean isPrimary;

    @Column(name = "PhotoStorageKey", length = 300)
    String photoStorageKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "PhotoSha256", length = 64)
    String photoSha256;

    /** CCCD back side storage key (front remains PhotoStorageKey). */
    @Column(name = "PhotoBackStorageKey", length = 300)
    String photoBackStorageKey;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "PhotoBackSha256", length = 64)
    String photoBackSha256;

    @Enumerated(EnumType.STRING)
    @Column(name = "ReviewStatus", length = 10)
    IdentityReviewStatus reviewStatus;

    @Column(name = "RejectReason", length = 300)
    String rejectReason;
}
