package vn.unipass.clearing.application.usecase;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.domain.error.ProfileNotFound;
import vn.unipass.clearing.domain.model.PassengerProfile;

/** Reads the signed-in passenger's own profile. Source: SPECS Q-A44. */
@Service
public class GetPassengerProfile {

    private final PassengerAccounts passengers;
    private final PassengerProfileStore profiles;

    /** Wires the passenger reads and profile store. Source: Q-A44. */
    public GetPassengerProfile(PassengerAccounts passengers, PassengerProfileStore profiles) {
        this.passengers = passengers;
        this.profiles = profiles;
    }

    /** The profile, or not-found when the passenger has not saved it yet. Source: Q-A44. */
    @Transactional(readOnly = true)
    public PassengerProfile get(UUID accountId) {
        passengers.require(accountId);
        return profiles.findByAccount(accountId).orElseThrow(ProfileNotFound::new);
    }
}
