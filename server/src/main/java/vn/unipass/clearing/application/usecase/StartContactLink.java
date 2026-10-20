package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.IdGenerator;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.domain.error.ContactTaken;
import vn.unipass.clearing.domain.error.MethodAlreadyLinked;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.OtpPurpose;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.UserAccount;

/** Link the other method, first step: send a LINK_CONTACT code to the new address. Source: SPECS Q-A45, Q-A47, Q-A48. */
@Service
public class StartContactLink {

    private final PassengerAccounts passengers;
    private final MfaFactorStore factors;
    private final ContactUsage contacts;
    private final OtpChallenges otp;
    private final IdGenerator ids;
    private final Clock clock;

    /** Wires the passenger reads, factor store, in-use check, OTP flow, id source and clock. Source: Q-A47. */
    public StartContactLink(PassengerAccounts passengers, MfaFactorStore factors, ContactUsage contacts,
            OtpChallenges otp, IdGenerator ids, Clock clock) {
        this.passengers = passengers;
        this.factors = factors;
        this.contacts = contacts;
        this.otp = otp;
        this.ids = ids;
        this.clock = clock;
    }

    /**
     * Accepts only the method the account lacks (one email and one phone, fixed once verified), refuses an address that
     * belongs to another account, then sends the code to that address. Source: Q-A45, Q-A47, Q-A48.
     */
    @Transactional
    public Instant start(UUID accountId, RegistrationMethod method, String rawAddress) {
        UserAccount account = passengers.require(accountId);
        String address = method.normalize(rawAddress);
        if (passengers.verifiedAddress(account, method).isPresent()) {
            throw new MethodAlreadyLinked();
        }
        if (contacts.isUsedByOther(method.factorType(), address, accountId)) {
            throw new ContactTaken();
        }
        Optional<MfaFactor> existing = factors.find(accountId, method.factorType());
        MfaFactor factor = existing.orElseGet(
                () -> MfaFactor.create(ids.next(), accountId, method.factorType(), address, false));
        factor.changeUnverifiedDestination(address);
        return otp.issue(factor, OtpPurpose.LINK_CONTACT, new AuditStamp(accountId, clock.instant()));
    }
}
