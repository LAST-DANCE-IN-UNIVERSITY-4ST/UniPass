package vn.unipass.clearing.application.usecase;

import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.AccountStatus;
import vn.unipass.clearing.domain.model.FactorType;

/** One email, one phone: tells whether an address already belongs to another account. Source: SPECS Q-A45, Q-A47. */
@Component
public class ContactUsage {

    private static final UUID NO_ACCOUNT = new UUID(0L, 0L);

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;
    private final PassengerProfileStore profiles;

    /** Wires the account, factor and profile stores. Source: Q-A45. */
    public ContactUsage(UserAccountStore accounts, MfaFactorStore factors, PassengerProfileStore profiles) {
        this.accounts = accounts;
        this.factors = factors;
        this.profiles = profiles;
    }

    /**
     * True when the normalized address is the sign-in identifier of another non-PENDING account, a verified linked
     * contact of another account, or in another passenger profile. A PENDING sign-up never counts. Source: Q-A45.
     */
    public boolean isUsedByOther(FactorType type, String address, UUID exceptAccountId) {
        UUID except = exceptAccountId == null ? NO_ACCOUNT : exceptAccountId;
        boolean identifier = accounts.findByLoginIdentifier(address)
                .filter(a -> !a.id().equals(except) && a.status() != AccountStatus.PENDING)
                .isPresent();
        boolean linked = factors.findVerifiedByDestination(type, address)
                .filter(f -> !f.userAccountId().equals(except))
                .isPresent();
        boolean inProfile = type == FactorType.SMS_OTP
                ? profiles.phoneUsedByOther(address, except)
                : profiles.emailUsedByOther(address, except);
        return identifier || linked || inProfile;
    }
}
