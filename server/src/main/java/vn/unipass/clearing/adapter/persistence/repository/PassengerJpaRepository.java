package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.clearing.adapter.persistence.entity.PassengerEntity;

/** Spring Data access to tblPassenger for app accounts. Source: docs/database/03-passenger-identity-entitlement.md §4.1, SPECS Q-A38, Q-A45. */
public interface PassengerJpaRepository extends JpaRepository<PassengerEntity, UUID> {

    /** The profile linked to an account (UX_tblPassenger_UserAccount). Source: UP-PAX-02. */
    Optional<PassengerEntity> findByUserAccountId(UUID userAccountId);

    /** Whether another profile holds the email, ignoring case. Source: Q-A45. */
    @Query("""
            select count(p) > 0 from ClearingPassenger p
             where lower(p.email) = lower(:email)
               and (p.userAccountId is null or p.userAccountId <> :exceptAccountId)
            """)
    boolean emailUsedByOther(@Param("email") String email, @Param("exceptAccountId") UUID exceptAccountId);

    /** Whether another profile holds the phone, by its keyed hash (IX_tblPassenger_PhoneHash). Source: Q-A45. */
    @Query("""
            select count(p) > 0 from ClearingPassenger p
             where p.phoneHash = :phoneHash
               and (p.userAccountId is null or p.userAccountId <> :exceptAccountId)
            """)
    boolean phoneUsedByOther(@Param("phoneHash") byte[] phoneHash, @Param("exceptAccountId") UUID exceptAccountId);
}
