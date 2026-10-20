package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.AccessTokenIssuer.AccessToken;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Second staff sign-in step: the LOGIN OTP from mail. Source: SPECS Q-A13.2, N4, B21, P13, srs-01 UP-IAM-13. */
@Service
public class CompleteStaffSignIn {

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final OtpChallenges otp;
    private final SessionStarter sessions;
    private final Clock clock;

    /** Wires the stores, OTP flow, session starter and clock. Source: B21. */
    public CompleteStaffSignIn(UserAccountStore accounts, MfaFactorStore factors, OtpChallenges otp,
            SessionStarter sessions, Clock clock) {
        this.accounts = accounts;
        this.factors = factors;
        this.otp = otp;
        this.sessions = sessions;
        this.clock = clock;
    }

    /** Accepts the LOGIN code once within 3 minutes and issues the token; wrong tries are kept even though the call fails. Source: UP-IAM-13, P13, P19. */
    @Transactional(noRollbackFor = AuthError.class)
    public AccessToken verify(String identifier, String code) {
        Instant now = clock.instant();
        UserAccount account = accounts.findByLoginIdentifier(LoginIdentifiers.normalize(identifier))
                .filter(a -> a.userType() == UserType.STAFF)
                .orElseThrow(OtpNotPending::new);
        account.checkCanSignIn(now);
        MfaFactor mail = factors.find(account.id(), FactorType.EMAIL_OTP).orElseThrow(OtpNotPending::new);

        Optional<AuthError> rejection = otp.check(mail, OtpPurpose.LOGIN, code, new AuditStamp(account.id(), now));
        if (rejection.isPresent()) {
            throw rejection.get();
        }
        return sessions.start(account, now);
    }
}
