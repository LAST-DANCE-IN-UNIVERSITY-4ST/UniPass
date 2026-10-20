package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.IdGenerator;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PasswordHasher;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.IdentifierTaken;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.service.PasswordPolicy;

/** Sign-up steps 1–2: email or phone plus password; the code goes through the chosen channel. Source: srs-01 UP-IAM-18, SPECS §4.9 (Q-A39, Q-A44), Q-A45. */
@Service
public class RegisterPassenger {

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final PasswordHasher passwords;
    private final OtpChallenges otp;
    private final ContactUsage contacts;
    private final IdGenerator ids;
    private final Clock clock;

    /** Wires the stores, hasher, OTP flow, in-use check, id source and clock. Source: UP-IAM-18. */
    public RegisterPassenger(UserAccountStore accounts, MfaFactorStore factors, PasswordHasher passwords,
            OtpChallenges otp, ContactUsage contacts, IdGenerator ids, Clock clock) {
        this.accounts = accounts;
        this.factors = factors;
        this.passwords = passwords;
        this.otp = otp;
        this.contacts = contacts;
        this.ids = ids;
        this.clock = clock;
    }

    /**
     * Creates a PENDING PASSENGER account whose identifier is the chosen email (lower case) or phone (E.164), one factor
     * of the same kind, and sends the REGISTER code through it. A used address is refused; a PENDING one starts again
     * with a new password and code. Never creates STAFF. Source: UP-IAM-17, UP-IAM-18, Q-A39, Q-A44, Q-A45.
     */
    @Transactional
    public Instant register(RegistrationMethod method, String rawIdentifier, String password) {
        String identifier = method.normalize(rawIdentifier);
        PasswordPolicy.check(password);
        Instant now = clock.instant();

        Optional<UserAccount> existing = accounts.findByLoginIdentifier(identifier);
        if (existing.isPresent() && existing.get().status() != AccountStatus.PENDING) {
            throw new IdentifierTaken();
        }
        UUID except = existing.map(UserAccount::id).orElse(null);
        if (contacts.isUsedByOther(method.factorType(), identifier, except)) {
            throw new IdentifierTaken();
        }
        String passwordHash = passwords.hash(password);
        if (existing.isPresent()) {
            return registerAgain(existing.get(), method, identifier, passwordHash, now);
        }

        UserAccount account = UserAccount.newPassenger(ids.next(), identifier, passwordHash, now);
        AuditStamp stamp = new AuditStamp(account.id(), now);
        accounts.save(account, stamp);
        MfaFactor factor = MfaFactor.create(ids.next(), account.id(), method.factorType(), identifier, false);
        return otp.issue(factor, OtpPurpose.REGISTER, stamp);
    }

    /** Sign-up again on a PENDING identifier: new code first (it may be refused within 60 s), then the new password. Source: Q-A44, P10. */
    private Instant registerAgain(UserAccount account, RegistrationMethod method, String identifier, String passwordHash,
            Instant now) {
        AuditStamp stamp = new AuditStamp(account.id(), now);
        MfaFactor factor = factors.find(account.id(), method.factorType())
                .orElseGet(() -> MfaFactor.create(ids.next(), account.id(), method.factorType(), identifier, false));
        Instant expiresAt = otp.issue(factor, OtpPurpose.REGISTER, stamp);
        account.replacePendingPassword(passwordHash);
        accounts.save(account, stamp);
        return expiresAt;
    }
}
