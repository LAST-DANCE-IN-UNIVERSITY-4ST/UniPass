package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PasswordHasher;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.WrongPassword;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** First sign-in step: identifier (or linked contact) and password. Source: srs-01 UP-IAM-02, UP-IAM-12, SPECS B17–B21, Q-A13.2, N4, Q-A46. */
@Service
public class StartSignIn {

    private final AccountLookup lookup;
    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final PasswordHasher passwords;
    private final OtpChallenges otp;
    private final SessionStarter sessions;
    private final Clock clock;

    /** Wires the lookup, stores, hashers, OTP flow, session starter and clock. Source: B17–B21. */
    public StartSignIn(AccountLookup lookup, UserAccountStore accounts, MfaFactorStore factors, PasswordHasher passwords,
            OtpChallenges otp, SessionStarter sessions, Clock clock) {
        this.lookup = lookup;
        this.accounts = accounts;
        this.factors = factors;
        this.passwords = passwords;
        this.otp = otp;
        this.sessions = sessions;
        this.clock = clock;
    }

    /**
     * Checks the password; a wrong one is counted (the fifth locks for 15 minutes) and kept even though the call fails.
     * A correct one sends a LOGIN OTP to staff mail, or signs a passenger in directly. A passenger may type the sign-up
     * identifier or a verified linked contact. Source: UP-IAM-02, UP-IAM-12, Q-A9, Q-A13.2, N4, P5, Q-A46.
     */
    @Transactional(noRollbackFor = AuthError.class)
    public SignInResult signIn(String identifier, String password) {
        Instant now = clock.instant();
        UserAccount account = lookup.find(identifier).map(AccountLookup.Located::account)
                .orElseThrow(WrongPassword::forUnknownAccount);
        account.checkCanSignIn(now);
        AuditStamp stamp = new AuditStamp(account.id(), now);

        boolean correct = account.passwordHash().map(hash -> passwords.matches(password, hash)).orElse(false);
        if (!correct) {
            AuthError rejection = account.recordWrongPassword(now);
            accounts.save(account, stamp);
            throw rejection;
        }
        account.recordCorrectPassword();
        accounts.save(account, stamp);

        if (account.userType() == UserType.STAFF) {
            MfaFactor mail = factors.find(account.id(), FactorType.EMAIL_OTP)
                    .orElseThrow(() -> new IllegalStateException("staff account has no EMAIL_OTP factor"));
            return new SignInResult.OtpRequired(otp.issue(mail, OtpPurpose.LOGIN, stamp));
        }
        return new SignInResult.SignedIn(sessions.start(account, now));
    }
}
