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
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.UserType;

/** Row of tblUserAccount. Source: V02__iam.sql, docs/database/01-iam-rbac.md §4.1. */
@Entity
@Table(name = "tblUserAccount")
public class UserAccountEntity {

    @Id
    @Column(name = "UserAccountId")
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "UserType", nullable = false, length = 10)
    private UserType userType;

    @Column(name = "LoginIdentifier", nullable = false, columnDefinition = "citext")
    private String loginIdentifier;

    @Column(name = "PasswordHash", length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 15)
    private AccountStatus status;

    @Column(name = "FailedLoginCount", nullable = false)
    private short failedLoginCount;

    @Column(name = "LockedUntil")
    private Instant lockedUntil;

    @Column(name = "LastLoginAt")
    private Instant lastLoginAt;

    @Column(name = "PasswordChangedAt")
    private Instant passwordChangedAt;

    @Column(name = "MustChangePassword", nullable = false)
    private boolean mustChangePassword;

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
    protected UserAccountEntity() {
    }

    /** Starts a new row with its creation stamp. Source: 01 §3 (CreatedBy NOT NULL). */
    public UserAccountEntity(UUID id, UserType userType, String loginIdentifier, Instant createdAt, UUID createdBy) {
        this.id = id;
        this.userType = userType;
        this.loginIdentifier = loginIdentifier;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    /** Copies the mutable account fields and the update stamp. Source: 01 §4.1. */
    public void update(String passwordHash, AccountStatus status, short failedLoginCount, Instant lockedUntil,
            Instant lastLoginAt, Instant passwordChangedAt, boolean mustChangePassword, Instant updatedAt,
            UUID updatedBy) {
        this.passwordHash = passwordHash;
        this.status = status;
        this.failedLoginCount = failedLoginCount;
        this.lockedUntil = lockedUntil;
        this.lastLoginAt = lastLoginAt;
        this.passwordChangedAt = passwordChangedAt;
        this.mustChangePassword = mustChangePassword;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
    }

    /** Column UserAccountId. Source: 01 §4.1. */
    public UUID getId() {
        return id;
    }

    /** Column UserType. Source: 01 §4.1. */
    public UserType getUserType() {
        return userType;
    }

    /** Column LoginIdentifier. Source: 01 §4.1. */
    public String getLoginIdentifier() {
        return loginIdentifier;
    }

    /** Column PasswordHash. Source: 01 §4.1. */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** Column Status. Source: 01 §4.1. */
    public AccountStatus getStatus() {
        return status;
    }

    /** Column FailedLoginCount. Source: 01 §4.1. */
    public short getFailedLoginCount() {
        return failedLoginCount;
    }

    /** Column LockedUntil. Source: 01 §4.1. */
    public Instant getLockedUntil() {
        return lockedUntil;
    }

    /** Column LastLoginAt. Source: 01 §4.1. */
    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    /** Column PasswordChangedAt. Source: 01 §4.1. */
    public Instant getPasswordChangedAt() {
        return passwordChangedAt;
    }

    /** Column MustChangePassword. Source: 01 §4.1. */
    public boolean isMustChangePassword() {
        return mustChangePassword;
    }
}
