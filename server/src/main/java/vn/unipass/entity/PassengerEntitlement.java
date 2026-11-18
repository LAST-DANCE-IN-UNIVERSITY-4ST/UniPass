package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Approved or pending benefit on a passenger. Source: docs/database/03-passenger-identity-entitlement.md §4.5. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassengerEntitlement")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PassengerEntitlement extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "PassengerEntitlementId", nullable = false, updatable = false)
    UUID passengerEntitlementId;

    @Column(name = "PassengerId", nullable = false)
    UUID passengerId;

    @Column(name = "EntitlementTypeId", nullable = false)
    Short entitlementTypeId;

    @Column(name = "ApprovalStatus", nullable = false, length = 10)
    String approvalStatus;

    @Column(name = "ValidFrom", nullable = false)
    LocalDate validFrom;

    @Column(name = "ValidTo")
    LocalDate validTo;

    @Column(name = "SourceChannel", nullable = false, length = 15)
    String sourceChannel;

    @Column(name = "IssuerName", length = 200)
    String issuerName;

    @Column(name = "IssuerReference", length = 60)
    String issuerReference;

    /** Hạn in trên giấy tờ minh chứng (thẻ SV, giấy xác nhận…). Khác ValidTo (hạn ưu đãi hệ thống). */
    @Column(name = "DocumentExpiry", length = 80)
    String documentExpiry;

    @Column(name = "ReviewedBy")
    UUID reviewedBy;

    @Column(name = "ReviewedAt")
    OffsetDateTime reviewedAt;

    @Column(name = "RejectReason", length = 300)
    String rejectReason;

    /** Result of comparing the proof with the citizen ID (name, date of birth, place), for the staff who decide. */
    @Column(name = "MatchNote", length = 400)
    String matchNote;
}
