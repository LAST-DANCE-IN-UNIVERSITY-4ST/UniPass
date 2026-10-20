package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.domain.error.AuthError;
import vn.unipass.clearing.domain.error.ContactTaken;
import vn.unipass.clearing.domain.error.OtpNotPending;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.RegistrationMethod;

/** Link the other method, second step: the LINK_CONTACT code makes the address a verified sign-in contact. Source: SPECS Q-A46, Q-A47, Q-A37. */
@Service
public class VerifyContactLink {

    private final PassengerAccounts passengers;
    private final MfaFactorStore factors;
    private final ContactUsage contacts;
    private final PassengerProfileStore profiles;
    private final OtpChallenges otp;
    private final Clock clock;

    /** Wires the passenger reads, factor and profile stores, in-use check, OTP flow and clock. Source: Q-A47. */
    public VerifyContactLink(PassengerAccounts passengers, MfaFactorStore factors, ContactUsage contacts,
            PassengerProfileStore profiles, OtpChallenges otp, Clock clock) {
        this.passengers = passengers;
        this.factors = factors;
        this.contacts = contacts;
        this.profiles = profiles;
        this.otp = otp;
        this.clock = clock;
    }

    /**
     * Refuses an address another account took meanwhile, checks the code once within 3 minutes, marks the factor verified,
     * and writes it into the profile when there is one (a phone raises the level to PHONE_OTP). Returns the profile if any.
     * Source: Q-A37, Q-A45, Q-A46, Q-A47.
     */
    @Transactional(noRollbackFor = AuthError.class)
    public Optional<PassengerProfile> verify(UUID accountId, RegistrationMethod method, String code) {
        passengers.require(accountId);
        MfaFactor factor = factors.find(accountId, method.factorType())
                .filter(f -> !f.verified())
                .orElseThrow(OtpNotPending::new);
        String address = factor.destination().orElseThrow(OtpNotPending::new);
        if (contacts.isUsedByOther(method.factorType(), address, accountId)) {
            throw new ContactTaken();
        }
        AuditStamp stamp = new AuditStamp(accountId, clock.instant());
        Optional<AuthError> rejection = otp.check(factor, OtpPurpose.LINK_CONTACT, code, stamp);
        if (rejection.isPresent()) {
            throw rejection.get();
        }
        Optional<PassengerProfile> profile = profiles.findByAccount(accountId);
        profile.ifPresent(p -> {
            if (method == RegistrationMethod.PHONE) {
                p.linkPhone(address);
            } else {
                p.linkEmail(address);
            }
            profiles.save(p, stamp);
        });
        return profile;
    }
}
