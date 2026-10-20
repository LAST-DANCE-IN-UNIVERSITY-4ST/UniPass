package vn.unipass.clearing.application.usecase;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.unipass.clearing.application.port.IdGenerator;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.PassengerProfile;
import vn.unipass.clearing.domain.model.RegistrationMethod;
import vn.unipass.clearing.domain.model.UserAccount;
import vn.unipass.clearing.domain.service.VerificationLevels;

/** Sign-up step 4 and later edits: create or update the passenger profile. Source: SPECS Q-A36, Q-A37, Q-A41, Q-A44, Q-A49. */
@Service
public class SavePassengerProfile {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");

    private final PassengerAccounts passengers;
    private final PassengerProfileStore profiles;
    private final IdGenerator ids;
    private final Clock clock;

    /** Wires the passenger reads, profile store, id source and clock. Source: Q-A44. */
    public SavePassengerProfile(PassengerAccounts passengers, PassengerProfileStore profiles, IdGenerator ids,
            Clock clock) {
        this.passengers = passengers;
        this.profiles = profiles;
        this.ids = ids;
        this.clock = clock;
    }

    /** Input of the profile form; contacts are not part of it. Source: Q-A41, Q-A49. */
    public record ProfileForm(String fullName, LocalDate dateOfBirth, String gender, String preferredLanguage) {
    }

    /**
     * Checks the form, then updates the existing profile or creates it with the verified email and phone of the account and
     * the starting level (verified phone → PHONE_OTP, else NONE). Source: Q-A36, Q-A37, Q-A41, Q-A44, Q-A49.
     */
    @Transactional
    public PassengerProfile save(UUID accountId, ProfileForm form) {
        UserAccount account = passengers.require(accountId);
        PassengerProfile.Details details = PassengerProfile.checkDetails(form.fullName(), form.dateOfBirth(),
                form.gender(), form.preferredLanguage(), LocalDate.now(clock.withZone(VIETNAM)));
        AuditStamp stamp = new AuditStamp(accountId, clock.instant());

        Optional<PassengerProfile> existing = profiles.findByAccount(accountId);
        PassengerProfile profile;
        if (existing.isPresent()) {
            profile = existing.get();
            profile.update(details);
        } else {
            profile = PassengerProfile.create(ids.next(), accountId, details,
                    passengers.verifiedAddress(account, RegistrationMethod.EMAIL).orElse(null),
                    passengers.verifiedAddress(account, RegistrationMethod.PHONE).orElse(null),
                    VerificationLevels.forNewProfile(passengers.hasVerifiedPhone(account)));
        }
        profiles.save(profile, stamp);
        return profile;
    }
}
