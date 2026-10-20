package vn.unipass.clearing.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import vn.unipass.clearing.domain.error.AccountDisabled;
import vn.unipass.clearing.domain.error.AccountLocked;
import vn.unipass.clearing.domain.error.AccountPending;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.WrongPassword;

/** A login account and its sign-in rules. Source: docs/database/01-iam-rbac.md §4.1, srs-01 UP-IAM-01, UP-IAM-12. */
public final class UserAccount {

    public static final int MAX_WRONG_PASSWORDS = 5;
    public static final Duration LOCK_DURATION = Duration.ofMinutes(15);

    private final UUID id;
    private final UserType userType;
    private final String loginIdentifier;
    private String passwordHash;
    private AccountStatus status;
    private int failedLoginCount;
    private Instant lockedUntil;
    private Instant lastLoginAt;
    private Instant passwordChangedAt;
    private final boolean mustChangePassword;

    /** Rebuilds an account from stored values. Source: 01 §4.1. */
    public UserAccount(UUID id, UserType userType, String loginIdentifier, String passwordHash, AccountStatus status,
            int failedLoginCount, Instant lockedUntil, Instant lastLoginAt, Instant passwordChangedAt,
            boolean mustChangePassword) {
        this.id = Objects.requireNonNull(id, "id");
        this.userType = Objects.requireNonNull(userType, "userType");
        this.loginIdentifier = Objects.requireNonNull(loginIdentifier, "loginIdentifier");
        this.passwordHash = passwordHash;
        this.status = Objects.requireNonNull(status, "status");
        this.failedLoginCount = failedLoginCount;
        this.lockedUntil = lockedUntil;
        this.lastLoginAt = lastLoginAt;
        this.passwordChangedAt = passwordChangedAt;
        this.mustChangePassword = mustChangePassword;
    }

    /** Opens a seeded staff account, active from the start. Source: srs-01 §3.3, UP-IAM-17, SPECS P11. */
    public static UserAccount newStaff(UUID id, String email, String passwordHash, Instant now) {
        return new UserAccount(id, UserType.STAFF, email, passwordHash, AccountStatus.ACTIVE, 0, null, null, now, false);
    }

    /** Opens a self-registered passenger account that waits for the OTP; the identifier is the chosen email or phone. Source: srs-01 UP-IAM-18, SPECS Q-A39. */
    public static UserAccount newPassenger(UUID id, String normalizedIdentifier, String passwordHash, Instant now) {
        return new UserAccount(id, UserType.PASSENGER, normalizedIdentifier, passwordHash, AccountStatus.PENDING, 0,
                null, null, now, false);
    }

    /** Rejects sign-in for a pending, disabled, or currently locked account. Source: UP-IAM-12, UP-IAM-18, SPECS B18, B20, P5, P7. */
    public void checkCanSignIn(Instant now) {
        if (status == AccountStatus.PENDING) {
            throw new AccountPending();
        }
        if (status == AccountStatus.DISABLED || status == AccountStatus.LOCKED) {
            throw new AccountDisabled();
        }
        if (lockedUntil != null && now.isBefore(lockedUntil)) {
            throw new AccountLocked(lockedUntil);
        }
    }

    /** Counts a wrong password; the fifth in a row locks the account for 15 minutes and restarts the count. Source: UP-IAM-12, Q-A9, P8. */
    public AuthError recordWrongPassword(Instant now) {
        failedLoginCount++;
        if (failedLoginCount >= MAX_WRONG_PASSWORDS) {
            failedLoginCount = 0;
            lockedUntil = now.plus(LOCK_DURATION);
            return new AccountLocked(lockedUntil);
        }
        return WrongPassword.forKnownAccount(MAX_WRONG_PASSWORDS - failedLoginCount);
    }

    /** A correct password clears the wrong-password count. Source: UP-IAM-12. */
    public void recordCorrectPassword() {
        failedLoginCount = 0;
        lockedUntil = null;
    }

    /** Starts the one current session; an older token no longer matches. Source: SPECS Q-A20, P19. */
    public Instant startSession(Instant now) {
        lastLoginAt = now.truncatedTo(ChronoUnit.MILLIS);
        return lastLoginAt;
    }

    /** Tells whether a token's sign-in time is still the account's current session. Source: P19. */
    public boolean isCurrentSession(Instant loginAt) {
        return lastLoginAt != null && lastLoginAt.equals(loginAt);
    }

    /** Turns a registered passenger active after the correct OTP. Source: UP-IAM-18. */
    public void activate() {
        if (status == AccountStatus.PENDING) {
            status = AccountStatus.ACTIVE;
        }
    }

    /** Replaces the password after a verified reset; this also lifts the lock. Source: UP-IAM-13, docs/database/01-iam-rbac.md §4.5. */
    public void changePassword(String newPasswordHash, Instant now) {
        passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash");
        passwordChangedAt = now;
        failedLoginCount = 0;
        lockedUntil = null;
    }

    /** Account id, also the JWT subject. Source: 01 §3. */
    public UUID id() {
        return id;
    }

    /** Account kind. Source: UP-IAM-01. */
    public UserType userType() {
        return userType;
    }

    /** Normalized sign-in identifier. Source: 01 §4.1. */
    public String loginIdentifier() {
        return loginIdentifier;
    }

    /** Stored BCrypt hash; absent for SYSTEM. Source: 01 §4.1, P5. */
    public Optional<String> passwordHash() {
        return Optional.ofNullable(passwordHash);
    }

    /** Current status. Source: 01 §4.1. */
    public AccountStatus status() {
        return status;
    }

    /** Wrong passwords since the last success or lock. Source: UP-IAM-12. */
    public int failedLoginCount() {
        return failedLoginCount;
    }

    /** End of the current or last lock. Source: UP-IAM-12. */
    public Optional<Instant> lockedUntil() {
        return Optional.ofNullable(lockedUntil);
    }

    /** Start of the current session. Source: P19. */
    public Optional<Instant> lastLoginAt() {
        return Optional.ofNullable(lastLoginAt);
    }

    /** Last password change. Source: 01 §4.1. */
    public Optional<Instant> passwordChangedAt() {
        return Optional.ofNullable(passwordChangedAt);
    }

    /** Stored flag; P0 never forces a change. Source: P11. */
    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    /** Replaces the password of a passenger who registers again before verifying. Source: SPECS P12. */
    public void replacePendingPassword(String newPasswordHash) {
        if (status == AccountStatus.PENDING) {
            passwordHash = Objects.requireNonNull(newPasswordHash, "newPasswordHash");
        }
    }
}
