package vn.unipass.clearing.application.usecase;

import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.OtpCodeGenerator;
import vn.unipass.clearing.application.port.OtpHasher;
import vn.unipass.clearing.application.port.OtpSender;
import vn.unipass.clearing.application.port.OtpSender.OtpMessage;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;

/** The one place that issues and checks OTP codes for every flow, so the code rule changes in one class. Source: SPECS Q-A10, P9, srs-01 UP-IAM-13, UP-IAM-16. */
@Component
public class OtpChallenges {

    private final MfaFactorStore factors;
    private final OtpCodeGenerator codes;
    private final OtpHasher hasher;
    private final OtpSender sender;

    /** Wires the factor store, code source, hasher and sender. Source: P9. */
    public OtpChallenges(MfaFactorStore factors, OtpCodeGenerator codes, OtpHasher hasher, OtpSender sender) {
        this.factors = factors;
        this.codes = codes;
        this.hasher = hasher;
        this.sender = sender;
    }

    /** Generates a six-digit code, stores only its hash on the factor, and sends it through OtpSender. Source: UP-IAM-13, UP-IAM-16. */
    public Instant issue(MfaFactor factor, OtpPurpose purpose, AuditStamp stamp) {
        String code = codes.next();
        Instant expiresAt = factor.issueChallenge(hasher.hash(purpose, factor.id(), code), stamp.at());
        factors.save(factor, stamp);
        sender.send(new OtpMessage(factor.factorType(), factor.destination().orElse(""), code, purpose, expiresAt));
        return expiresAt;
    }

    /** Checks the entered code for this purpose, saves the new try count, and returns the rejection if any. Source: UP-IAM-13, P9. */
    public Optional<AuthError> check(MfaFactor factor, OtpPurpose purpose, String code, AuditStamp stamp) {
        Optional<AuthError> rejection = factor.checkChallenge(
                storedHash -> hasher.matches(purpose, factor.id(), code, storedHash), stamp.at());
        factors.save(factor, stamp);
        return rejection;
    }
}
