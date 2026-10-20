package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.IdentifierTaken;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;
import vn.unipass.clearing.domain.model.SystemAccount;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Sign-up step 3: the REGISTER OTP activates the passenger, who can sign in before the profile exists. Source: srs-01 UP-IAM-18, SPECS Q-A44. */
@Service
public class VerifyPassengerRegistration {

    private static final String PASSENGER_ROLE = "PASSENGER";

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final RoleStore roles;
    private final OtpChallenges otp;
    private final ContactUsage contacts;
    private final SessionStarter sessions;
    private final Clock clock;

    /** Wires the stores, OTP flow, in-use check, session starter and clock. Source: UP-IAM-18. */
    public VerifyPassengerRegistration(UserAccountStore accounts, MfaFactorStore factors, RoleStore roles,
            OtpChallenges otp, ContactUsage contacts, SessionStarter sessions, Clock clock) {
        this.accounts = accounts;
        this.factors = factors;
        this.roles = roles;
        this.otp = otp;
        this.contacts = contacts;
        this.sessions = sessions;
        this.clock = clock;
    }

    /**
     * Accepts the REGISTER code once within 3 minutes on the chosen channel, turns the account ACTIVE, grants PASSENGER
     * by SYSTEM, and opens a session so the app can go on to the profile step. Source: UP-IAM-18, Q-A44, Q-A45.
     */
    @Transactional(noRollbackFor = AuthError.class)
    public AccessToken verify(RegistrationMethod method, String rawIdentifier, String code) {
        String identifier = method.normalize(rawIdentifier);
        Instant now = clock.instant();
        UserAccount account = accounts.findByLoginIdentifier(identifier)
                .filter(a -> a.userType() == UserType.PASSENGER && a.status() == AccountStatus.PENDING)
                .orElseThrow(OtpNotPending::new);
        MfaFactor factor = factors.find(account.id(), method.factorType()).orElseThrow(OtpNotPending::new);
        AuditStamp stamp = new AuditStamp(account.id(), now);

        Optional<AuthError> rejection = otp.check(factor, OtpPurpose.REGISTER, code, stamp);
        if (rejection.isPresent()) {
            throw rejection.get();
        }
        if (contacts.isUsedByOther(method.factorType(), identifier, account.id())) {
            throw new IdentifierTaken();
        }
        account.activate();
        accounts.save(account, stamp);
        RoleDefinition passenger = roles.findByCode(PASSENGER_ROLE)
                .orElseThrow(() -> new IllegalStateException("role PASSENGER is not seeded"));
        roles.grant(account.id(), new RoleGrant(passenger, null, now, null), SystemAccount.ID,
                new AuditStamp(SystemAccount.ID, now));
        return sessions.start(account, now);
    }
}
