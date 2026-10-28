package vn.unipass.service.impl;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.entity.Passenger;
import vn.unipass.repository.PassengerRepository;
import vn.unipass.repository.TransitAccountRepository;
import vn.unipass.service.AccountOwnership;

/**
 * Owner = the passenger whose profile is linked to the logged-in account and whose id is the PassengerId of the transit account
 * (docs/database/03-passenger-identity-entitlement.md §4.1, V07). One read of PassengerRepository, the exception Q2 (a) allows.
 */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PassengerAccountOwnership implements AccountOwnership {

    PassengerRepository passengerRepository;
    TransitAccountRepository transitAccountRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean isOwner(UUID userAccountId, UUID transitAccountId) {
        UUID passengerId = passengerRepository.findByUserAccountId(userAccountId)
                .map(Passenger::getPassengerId).orElse(null);
        if (passengerId == null) {
            return false;
        }
        return transitAccountRepository.findById(transitAccountId)
                .map(account -> passengerId.equals(account.getPassengerId())).orElse(false);
    }
}
