package vn.unipass.clearing.application.port;

import java.util.Optional;
import java.util.UUID;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.PassengerProfile;

/** Reads and writes the tblPassenger row of an app account (table owned by module Đo, written here by agreement). Source: SPECS Q-A36, Q-A38, Q-A45. */
public interface PassengerProfileStore {

    /** The profile linked to the account, if saved. Source: UP-PAX-02, Q-A44. */
    Optional<PassengerProfile> findByAccount(UUID userAccountId);

    /** Inserts or updates the profile; the phone is encrypted and hashed by the store. Source: Q-A35, Q-A36. */
    void save(PassengerProfile profile, AuditStamp stamp);

    /** Whether another profile (not linked to this account) holds the email, ignoring letter case. Source: Q-A45. */
    boolean emailUsedByOther(String email, UUID exceptAccountId);

    /** Whether another profile (not linked to this account) holds the phone, compared by PhoneHash. Source: Q-A45. */
    boolean phoneUsedByOther(String phoneE164, UUID exceptAccountId);
}
