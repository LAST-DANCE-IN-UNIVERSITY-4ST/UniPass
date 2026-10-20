package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PasswordHasher;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.service.PasswordPolicy;

/** Forgot password, second step: reset OTP plus the new password in one call. Source: srs-01 UP-IAM-13, SPECS P10, Q-A12, N2, Q-A50. */
@Service
public class ResetPassword {

    private final AccountLookup lookup;
    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final PasswordHasher passwords;
    private final OtpChallenges otp;
    private final Clock clock;

    /** Wires the lookup, stores, password hasher, OTP flow and clock. Source: UP-IAM-13. */
    public ResetPassword(AccountLookup lookup, UserAccountStore accounts, MfaFactorStore factors,
            PasswordHasher passwords, OtpChallenges otp, Clock clock) {
        this.lookup = lookup;
        this.accounts = accounts;
        this.factors = factors;
        this.passwords = passwords;
        this.otp = otp;
        this.clock = clock;
    }

    /**
     * Checks the new password rule, then the PASSWORD_RESET code on the same channel as the request; on success sets the
     * password, unlocks, and resets the count. Source: UP-IAM-13, N2, Q-A50.
     */
    @Transactional(noRollbackFor = AuthError.class)
    public void reset(String identifier, String code, String newPassword) {
        PasswordPolicy.check(newPassword);
        Instant now = clock.instant();
        AccountLookup.Located located = lookup.find(identifier).orElseThrow(OtpNotPending::new);
        UserAccount account = located.account();
        MfaFactor factor = factors.find(account.id(), located.channel()).orElseThrow(OtpNotPending::new);
        AuditStamp stamp = new AuditStamp(account.id(), now);

        Optional<AuthError> rejection = otp.check(factor, OtpPurpose.PASSWORD_RESET, code, stamp);
        if (rejection.isPresent()) {
            throw rejection.get();
        }
        account.changePassword(passwords.hash(newPassword), now);
        accounts.save(account, stamp);
    }
}
