package vn.unipass.clearing.application.usecase;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.error.NotAPassenger;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.model.UserType;

/** Shared reads for profile and contact calls: the caller must be a passenger; its verified email and phone. Source: SPECS Q-A44, Q-A47, Q-A49. */
@Component
public class PassengerAccounts {

    private final UserAccountStore accounts;
    private final MfaFactorStore factors;

    /** Wires the account and factor stores. Source: Q-A44. */
    public PassengerAccounts(UserAccountStore accounts, MfaFactorStore factors) {
        this.accounts = accounts;
        this.factors = factors;
    }

    /** The signed-in account, refused unless it is a passenger. Source: Q-A44, UP-IAM-04. */
    public UserAccount require(UUID accountId) {
        return accounts.findById(accountId)
                .filter(a -> a.userType() == UserType.PASSENGER)
                .orElseThrow(NotAPassenger::new);
    }

    /** The verified address of this kind: the sign-up identifier when it is of that kind, else a verified linked factor. Source: Q-A49. */
    public Optional<String> verifiedAddress(UserAccount account, RegistrationMethod method) {
        if (RegistrationMethod.of(account.loginIdentifier()) == method) {
            return Optional.of(account.loginIdentifier());
        }
        return factors.find(account.id(), method.factorType())
                .filter(MfaFactor::verified)
                .flatMap(MfaFactor::destination);
    }

    /** Whether a phone was verified by SMS OTP, at sign-up or by linking. Source: Q-A37. */
    public boolean hasVerifiedPhone(UserAccount account) {
        return factors.find(account.id(), FactorType.SMS_OTP).map(MfaFactor::verified).orElse(false);
    }
}
