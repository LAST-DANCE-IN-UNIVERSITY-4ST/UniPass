package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.persistence.entity.PassengerEntity;
import vn.unipass.clearing.application.port.PassengerProfileStore;
import vn.unipass.clearing.application.port.PhoneProtector;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.Gender;
import vn.unipass.clearing.domain.model.PassengerProfile;

/** PassengerProfileStore over JPA; encrypts and hashes the phone on the way in. Source: SPECS Q-A35, Q-A36, Q-A38. */
@Component
public class JpaPassengerProfileStore implements PassengerProfileStore {

    private final PassengerJpaRepository repository;
    private final PhoneProtector phones;

    /** Wires the repository and the phone protector. Source: Q-A35. */
    public JpaPassengerProfileStore(PassengerJpaRepository repository, PhoneProtector phones) {
        this.repository = repository;
        this.phones = phones;
    }

    /** Loads the account's profile and decrypts the phone. Source: Q-A44. */
    @Override
    public Optional<PassengerProfile> findByAccount(UUID userAccountId) {
        return repository.findByUserAccountId(userAccountId).map(this::toDomain);
    }

    /** Updates the row, or inserts it with the creation stamp. Source: Q-A36. */
    @Override
    public void save(PassengerProfile profile, AuditStamp stamp) {
        PassengerEntity entity = repository.findById(profile.passengerId())
                .orElseGet(() -> new PassengerEntity(profile.passengerId(), profile.userAccountId(), stamp.at(),
                        stamp.actor()));
        String phone = profile.phoneE164().orElse(null);
        entity.update(profile.fullName(), profile.dateOfBirth().orElse(null),
                profile.gender().map(Gender::name).orElse(null), profile.preferredLanguage(),
                profile.email().orElse(null),
                phone == null ? null : phones.encrypt(phone), phone == null ? null : phones.hash(phone),
                profile.verificationLevel(), stamp.at(), stamp.actor());
        repository.save(entity);
    }

    /** Email held by another profile. Source: Q-A45. */
    @Override
    public boolean emailUsedByOther(String email, UUID exceptAccountId) {
        return repository.emailUsedByOther(email, exceptAccountId);
    }

    /** Phone held by another profile, by hash. Source: Q-A45. */
    @Override
    public boolean phoneUsedByOther(String phoneE164, UUID exceptAccountId) {
        return repository.phoneUsedByOther(phones.hash(phoneE164), exceptAccountId);
    }

    /** Builds the domain profile, decrypting the phone. Source: Q-A35. */
    private PassengerProfile toDomain(PassengerEntity e) {
        String phone = e.getPhoneNumberEnc() == null ? null : phones.decrypt(e.getPhoneNumberEnc());
        Gender gender = e.getGender() == null ? null : Gender.valueOf(e.getGender());
        return new PassengerProfile(e.getId(), e.getUserAccountId(), e.getFullName(), e.getDateOfBirth(), gender,
                e.getPreferredLanguage(), e.getEmail(), phone, e.getVerificationLevel());
    }
}
