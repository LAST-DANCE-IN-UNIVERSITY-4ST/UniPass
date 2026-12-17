package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TransitAccount;

@Repository
public interface TransitAccountRepository extends JpaRepository<TransitAccount, UUID> {

    Optional<TransitAccount> findByPassengerId(UUID passengerId);

    // The open (not CLOSED) account of a passenger, newest first; closed accounts stay as history (UNI-28 D2).
    Optional<TransitAccount> findFirstByPassengerIdAndStatusNotOrderByOpenedAtDesc(UUID passengerId, vn.unipass.enums.TransitAccountStatus status);
}
