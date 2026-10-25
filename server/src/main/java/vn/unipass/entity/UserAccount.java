package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.domain.auth.LoginAttempts;
import vn.unipass.enums.UserAccountStatus;
import vn.unipass.enums.UserType;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblUserAccount")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserAccount extends BaseEntity {

    /** Fixed id of the SYSTEM account seeded by Flyway V17 (docs/database/01-iam-rbac.md §3, srs-01 UP-IAM-06). */
    public static final UUID SYSTEM_ACCOUNT_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");

    // UUID v4 assigned by the application with UUID.randomUUID() (Q71c), because a self-registered
    // passenger's CreatedBy is its own id and must be known before the insert (Q70).
    @Id
    @Column(name = "UserAccountId", nullable = false, updatable = false)
    UUID userAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "UserType", nullable = false, length = 10)
    UserType userType;

    // Unique across the system (01 §4.1, srs-01 UP-IAM-26, Q80).
    @Column(name = "LoginIdentifier", nullable = false, unique = true, columnDefinition = "citext")
    String loginIdentifier;

    @Column(name = "PasswordHash")
    String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 15)
    UserAccountStatus status;

    @Column(name = "FailedLoginCount", nullable = false)
    @Builder.Default
    Short failedLoginCount = 0;

    @Column(name = "LockedUntil")
    OffsetDateTime lockedUntil;

    @Column(name = "LastLoginAt")
    OffsetDateTime lastLoginAt;

    @Column(name = "PasswordChangedAt")
    OffsetDateTime passwordChangedAt;

    @Column(name = "MustChangePassword", nullable = false)
    @Builder.Default
    Boolean mustChangePassword = false;

    // Failed-login count and lock as the domain rule sees them (srs-01 UP-IAM-12).
    public LoginAttempts loginAttempts() {
        return new LoginAttempts(failedLoginCount, lockedUntil == null ? null : lockedUntil.toInstant());
    }

    // Stores the result of a domain decision on failed logins (UP-IAM-12, UP-IAM-13).
    public void applyLoginAttempts(LoginAttempts attempts) {
        this.failedLoginCount = (short) attempts.failedCount();
        this.lockedUntil = attempts.lockedUntil() == null ? null : attempts.lockedUntil().atOffset(ZoneOffset.UTC);
    }
}
