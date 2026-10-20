package vn.unipass.clearing.application.usecase;

import java.util.Optional;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.PhoneNumber;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Finds the account for what the user typed: its sign-in identifier, or a verified linked contact of a passenger. Source: SPECS Q-A46, Q-A50. */
@Component
public class AccountLookup {

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;

    /** Wires the account and factor stores. Source: Q-A46. */
    public AccountLookup(UserAccountStore accounts, MfaFactorStore factors) {
        this.accounts = accounts;
        this.factors = factors;
    }

    /** An account and the channel of the address that found it; staff always use their mail. Source: Q-A43, Q-A50. */
    public record Located(UserAccount account, FactorType channel) {
    }

    /** Tries the sign-in identifier first, then a verified linked email or phone of a passenger account. Source: Q-A46, Q-A50. */
    public Optional<Located> find(String typed) {
        String address = LoginIdentifiers.normalize(typed);
        FactorType channel = PhoneNumber.looksLikePhone(typed) ? FactorType.SMS_OTP : FactorType.EMAIL_OTP;
        Optional<UserAccount> byIdentifier = accounts.findByLoginIdentifier(address);
        if (byIdentifier.isPresent()) {
            UserAccount account = byIdentifier.get();
            return Optional.of(new Located(account, account.userType() == UserType.STAFF ? FactorType.EMAIL_OTP : channel));
        }
        return factors.findVerifiedByDestination(channel, address)
                .flatMap(f -> accounts.findById(f.userAccountId()))
                .filter(a -> a.userType() == UserType.PASSENGER)
                .map(a -> new Located(a, channel));
    }
}
