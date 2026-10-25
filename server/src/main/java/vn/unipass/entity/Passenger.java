package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.PassengerStatus;
import vn.unipass.enums.PassengerVerificationLevel;

/** Passenger profile, linked 0..1 to an account. Source: docs/database/03-passenger-identity-entitlement.md §4.1. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPassenger")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Passenger extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "PassengerId", nullable = false, updatable = false)
    UUID passengerId;

    @Column(name = "UserAccountId")
    UUID userAccountId;

    @Column(name = "FullName", nullable = false, length = 150)
    String fullName;

    @Column(name = "DateOfBirth")
    LocalDate dateOfBirth;

    @Column(name = "Gender", length = 10)
    String gender;

    @Column(name = "PhoneNumberEnc")
    byte[] phoneNumberEnc;

    @Column(name = "PhoneHash")
    byte[] phoneHash;

    @Column(name = "Email", length = 150)
    String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "VerificationLevel", nullable = false, length = 20)
    PassengerVerificationLevel verificationLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 10)
    PassengerStatus status;

    @Column(name = "PreferredLanguage", nullable = false, length = 5)
    String preferredLanguage;
}
