package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import vn.unipass.clearing.domain.model.VerificationLevel;

/**
 * Row of tblPassenger (module Đo's table, written here for app sign-up by agreement). Entity name is distinct so the
 * passenger module can map the same table. Source: V05__passenger.sql, docs/database/03-passenger-identity-entitlement.md §4.1, SPECS Q-A38.
 */
@Entity(name = "ClearingPassenger")
@Table(name = "tblPassenger")
public class PassengerEntity {

    @Id
    @Column(name = "PassengerId")
    private UUID id;

    @Column(name = "UserAccountId", updatable = false)
    private UUID userAccountId;

    @Column(name = "FullName", nullable = false, length = 150)
    private String fullName;

    @Column(name = "DateOfBirth")
    private LocalDate dateOfBirth;

    @Column(name = "Gender", length = 10)
    private String gender;

    @Column(name = "PhoneNumberEnc")
    private byte[] phoneNumberEnc;

    @Column(name = "PhoneHash")
    private byte[] phoneHash;

    @Column(name = "Email", length = 150)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "VerificationLevel", nullable = false, length = 20)
    private VerificationLevel verificationLevel;

    @Column(name = "Status", nullable = false, length = 10)
    private String status;

    @Column(name = "PreferredLanguage", nullable = false, length = 5)
    private String preferredLanguage;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "CreatedBy", nullable = false, updatable = false)
    private UUID createdBy;

    @Column(name = "UpdatedAt", nullable = false)
    private Instant updatedAt;

    @Column(name = "UpdatedBy", nullable = false)
    private UUID updatedBy;

    @Version
    @Column(name = "RowVersion", nullable = false)
    private Integer rowVersion;

    /** Required by JPA. Source: rule unipass-spring-boot (Persistence). */
    protected PassengerEntity() {
    }

    /** Starts a new ACTIVE row with its creation stamp. Source: Q-A36. */
    public PassengerEntity(UUID id, UUID userAccountId, Instant createdAt, UUID createdBy) {
        this.id = id;
        this.userAccountId = userAccountId;
        this.status = "ACTIVE";
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    /** Copies the profile fields and the update stamp. Source: 03 §4.1. */
    public void update(String fullName, LocalDate dateOfBirth, String gender, String preferredLanguage, String email,
            byte[] phoneNumberEnc, byte[] phoneHash, VerificationLevel verificationLevel, Instant updatedAt,
            UUID updatedBy) {
        this.fullName = fullName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.preferredLanguage = preferredLanguage;
        this.email = email;
        this.phoneNumberEnc = phoneNumberEnc;
        this.phoneHash = phoneHash;
        this.verificationLevel = verificationLevel;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }

    /** Column PassengerId. Source: 03 §4.1. */
    public UUID getId() {
        return id;
    }

    /** Column UserAccountId. Source: 03 §4.1. */
    public UUID getUserAccountId() {
        return userAccountId;
    }

    /** Column FullName. Source: 03 §4.1. */
    public String getFullName() {
        return fullName;
    }

    /** Column DateOfBirth. Source: 03 §4.1. */
    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    /** Column Gender. Source: 03 §4.1. */
    public String getGender() {
        return gender;
    }

    /** Column PhoneNumberEnc. Source: 03 §4.1. */
    public byte[] getPhoneNumberEnc() {
        return phoneNumberEnc;
    }

    /** Column PhoneHash. Source: 03 §4.1. */
    public byte[] getPhoneHash() {
        return phoneHash;
    }

    /** Column Email. Source: 03 §4.1. */
    public String getEmail() {
        return email;
    }

    /** Column VerificationLevel. Source: 03 §4.1. */
    public VerificationLevel getVerificationLevel() {
        return verificationLevel;
    }

    /** Column PreferredLanguage. Source: 03 §4.1. */
    public String getPreferredLanguage() {
        return preferredLanguage;
    }
}
