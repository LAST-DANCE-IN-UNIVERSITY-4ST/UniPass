package vn.unipass.clearing.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.unipass.clearing.domain.error.AccountLocked;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.WrongPassword;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Unit behaviors U1–U6 of .vibe/UNI-13/TEST.md. */
class UserAccountTest {

    private static final Instant T0 = Instant.parse("2026-10-20T01:00:00Z");

    @Test
    @DisplayName("U1 four wrong passwords do not lock; one attempt left")
    void u1_fourWrongPasswordsDoNotLock() {
        UserAccount account = activeStaff();
        account.recordWrongPassword(T0);
        account.recordWrongPassword(T0);
        account.recordWrongPassword(T0);

        AuthError fourth = account.recordWrongPassword(T0);

        assertThat(fourth).isInstanceOf(WrongPassword.class);
        assertThat(((WrongPassword) fourth).remainingAttempts()).hasValue(1); // UP-IAM-12
        assertThat(account.lockedUntil()).isEmpty();
    }

    @Test
    @DisplayName("U2 fifth wrong password locks until t0 + 15 minutes and restarts the count")
    void u2_fifthWrongPasswordLocks() {
        UserAccount account = activeStaffWithWrongPasswords(4);

        AuthError fifth = account.recordWrongPassword(T0);

        assertThat(fifth).isInstanceOf(AccountLocked.class);
        assertThat(account.lockedUntil()).contains(T0.plus(Duration.ofMinutes(15))); // UP-IAM-12
        assertThat(account.failedLoginCount()).isZero(); // P8
    }

    @Test
    @DisplayName("U3 still locked 14 minutes after the lock")
    void u3_lockHoldsBeforeFifteenMinutes() {
        UserAccount account = activeStaffWithWrongPasswords(4);
        account.recordWrongPassword(T0);

        assertThatThrownBy(() -> account.checkCanSignIn(T0.plus(Duration.ofMinutes(14))))
                .isInstanceOfSatisfying(AccountLocked.class,
                        e -> assertThat(e.lockedUntil()).isEqualTo(T0.plus(Duration.ofMinutes(15)))); // UP-IAM-12
    }

    @Test
    @DisplayName("U4 a correct password after three wrong ones resets the count")
    void u4_correctPasswordResetsCount() {
        UserAccount account = activeStaffWithWrongPasswords(3);

        account.recordCorrectPassword();

        assertThat(account.failedLoginCount()).isZero(); // UP-IAM-12
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
        "PENDING, vn.unipass.clearing.domain.error.AccountPending",
        "DISABLED, vn.unipass.clearing.domain.error.AccountDisabled"
    })
    @DisplayName("U5 pending and disabled accounts cannot sign in")
    void u5_pendingAndDisabledCannotSignIn(AccountStatus status, Class<? extends AuthError> expected) {
        UserAccount account = new UserAccount(UUID.randomUUID(), UserType.PASSENGER, "+84912345678", "hash", status, 0,
                null, null, null, false);

        assertThatThrownBy(() -> account.checkCanSignIn(T0)).isInstanceOf(expected); // srs-01 §4, P5
    }

    @Test
    @DisplayName("U6 changing the password lifts the lock")
    void u6_passwordChangeUnlocks() {
        UserAccount account = activeStaffWithWrongPasswords(4);
        account.recordWrongPassword(T0);

        account.changePassword("new-hash", T0.plus(Duration.ofMinutes(1)));

        assertThat(account.lockedUntil()).isEmpty(); // UP-IAM-13
        assertThatCode(() -> account.checkCanSignIn(T0.plus(Duration.ofMinutes(1)))).doesNotThrowAnyException();
    }

    private static UserAccount activeStaff() {
        return UserAccount.newStaff(UUID.randomUUID(), "staff@unipass.test", "hash", T0);
    }

    private static UserAccount activeStaffWithWrongPasswords(int count) {
        return new UserAccount(UUID.randomUUID(), UserType.STAFF, "staff@unipass.test", "hash", AccountStatus.ACTIVE,
                count, null, null, null, false);
    }
}
