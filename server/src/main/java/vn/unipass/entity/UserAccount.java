package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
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

    // Assigned by the service: CreatedBy and UpdatedBy of a new account point at its own id.
    @Id
    @Column(name = "UserAccountId", nullable = false, updatable = false)
    UUID userAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "UserType", nullable = false, length = 10)
    UserType userType;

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
}
