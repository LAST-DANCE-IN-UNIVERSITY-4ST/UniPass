package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** Forgot password: send a reset OTP through the channel of the address typed. Source: srs-01 UP-IAM-13, UP-IAM-16, SPECS P10, Q-A43, Q-A50. */
@Service
public class RequestPasswordReset {

    private final AccountLookup lookup;
    private final MfaFactorStore factors;
    private final OtpChallenges otp;
    private final Clock clock;

    /** Wires the lookup, factor store, OTP flow and clock. Source: UP-IAM-13. */
    public RequestPasswordReset(AccountLookup lookup, MfaFactorStore factors, OtpChallenges otp, Clock clock) {
        this.lookup = lookup;
        this.factors = factors;
        this.otp = otp;
        this.clock = clock;
    }

    /**
     * Sends a PASSWORD_RESET code: staff by mail, a passenger by the channel of the address typed (email → mail,
     * phone → SMS). An unknown or disabled account gets the same silent answer. Source: UP-IAM-13, P10, Q-A43, Q-A50.
     */
    @Transactional
    public void request(String identifier) {
        Instant now = clock.instant();
        Optional<AccountLookup.Located> located = lookup.find(identifier)
                .filter(l -> l.account().status() != AccountStatus.DISABLED);
        if (located.isEmpty()) {
            return;
        }
        Optional<MfaFactor> factor = factors.find(located.get().account().id(), located.get().channel());
        if (factor.isEmpty()) {
            return;
        }
        otp.issue(factor.get(), OtpPurpose.PASSWORD_RESET, new AuditStamp(located.get().account().id(), now));
    }
}
