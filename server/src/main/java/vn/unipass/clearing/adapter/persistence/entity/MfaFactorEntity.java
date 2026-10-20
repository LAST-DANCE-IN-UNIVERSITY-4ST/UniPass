package vn.unipass.clearing.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import vn.unipass.clearing.domain.model.FactorType;

/** Row of tblMfaFactor. Source: V14__iam_mfa_and_seed.sql, docs/database/01-iam-rbac.md §4.5. */
@Entity
@Table(name = "tblMfaFactor")
public class MfaFactorEntity {

    @Id
    @Column(name = "MfaFactorId")
    private UUID id;

    @Column(name = "UserAccountId", nullable = false, updatable = false)
    private UUID userAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "FactorType", nullable = false, length = 15, updatable = false)
    private FactorType factorType;

    @Column(name = "SecretEnc")
    private byte[] secretEnc;

    @Column(name = "Destination", length = 150)
    private String destination;

    @Column(name = "OtpHash", length = 255)
    private String otpHash;

    @Column(name = "OtpExpiresAt")
    private Instant otpExpiresAt;

    @Column(name = "OtpFailedCount", nullable = false)
    private short otpFailedCount;

    @Column(name = "IsVerified", nullable = false)
    private boolean verified;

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
    protected MfaFactorEntity() {
    }

    /** Starts a new row with its creation stamp. Source: 01 §3. */
    public MfaFactorEntity(UUID id, UUID userAccountId, FactorType factorType, Instant createdAt, UUID createdBy) {
        this.id = id;
        this.userAccountId = userAccountId;
        this.factorType = factorType;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    /** Copies the mutable factor fields and the update stamp. Source: 01 §4.5. */
    public void update(String destination, String otpHash, Instant otpExpiresAt, short otpFailedCount,
            boolean verified, Instant updatedAt, UUID updatedBy) {
        this.destination = destination;
        this.otpHash = otpHash;
        this.otpExpiresAt = otpExpiresAt;
        this.otpFailedCount = otpFailedCount;
        this.verified = verified;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }

    /** Column MfaFactorId. Source: 01 §4.5. */
    public UUID getId() {
        return id;
    }

    /** Column UserAccountId. Source: 01 §4.5. */
    public UUID getUserAccountId() {
        return userAccountId;
    }

    /** Column FactorType. Source: 01 §4.5. */
    public FactorType getFactorType() {
        return factorType;
    }

    /** Column Destination. Source: 01 §4.5. */
    public String getDestination() {
        return destination;
    }

    /** Column OtpHash. Source: 01 §4.5. */
    public String getOtpHash() {
        return otpHash;
    }

    /** Column OtpExpiresAt. Source: 01 §4.5. */
    public Instant getOtpExpiresAt() {
        return otpExpiresAt;
    }

    /** Column OtpFailedCount. Source: 01 §4.5. */
    public short getOtpFailedCount() {
        return otpFailedCount;
    }

    /** Column IsVerified. Source: 01 §4.5. */
    public boolean isVerified() {
        return verified;
    }
}
