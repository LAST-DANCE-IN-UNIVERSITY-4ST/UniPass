package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.ResetTokenService;
import vn.unipass.clearing.application.port.ResetTokenService.ResetToken;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.UserAccount;

/** Forgot password, step 2: check the reset OTP and hand back a reset token; the password is not changed yet. Source: SPECS §4.11 (B42), srs-01 UP-IAM-13. */
@Service
public class VerifyPasswordReset {

    private final AccountLookup lookup;
    private final MfaFactorStore factors;
    private final OtpChallenges otp;
    private final ResetTokenService resetTokens;
    private final Clock clock;

    /** Wires the lookup, factor store, OTP flow, reset tokens and clock. Source: B42. */
    public VerifyPasswordReset(AccountLookup lookup, MfaFactorStore factors, OtpChallenges otp,
            ResetTokenService resetTokens, Clock clock) {
        this.lookup = lookup;
        this.factors = factors;
        this.otp = otp;
        this.resetTokens = resetTokens;
        this.clock = clock;
    }

    /**
     * Accepts the PASSWORD_RESET code once within 3 minutes on the channel of the address typed (five wrong tries cancel it;
     * the try count is kept even though the call fails), then issues a reset token bound to PasswordChangedAt.
     * Source: UP-IAM-13, B42, B44, Q-A50.
     */
    @Transactional(noRollbackFor = AuthError.class)
    public ResetToken verify(String identifier, String code) {
        Instant now = clock.instant();
        AccountLookup.Located located = lookup.find(identifier).orElseThrow(OtpNotPending::new);
        UserAccount account = located.account();
        MfaFactor factor = factors.find(account.id(), located.channel()).orElseThrow(OtpNotPending::new);

        Optional<AuthError> rejection = otp.check(factor, OtpPurpose.PASSWORD_RESET, code, new AuditStamp(account.id(), now));
        if (rejection.isPresent()) {
            throw rejection.get();
        }
        return resetTokens.issue(account.id(), account.passwordChangedAt().map(Instant::toEpochMilli).orElse(0L));
    }
}
