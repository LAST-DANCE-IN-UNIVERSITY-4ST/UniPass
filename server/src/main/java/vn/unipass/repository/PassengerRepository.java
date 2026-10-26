package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Passenger;

@Repository
public interface PassengerRepository extends JpaRepository<Passenger, UUID> {

    // A passenger profile is linked 0..1 to an account (docs/database/03-passenger-identity-entitlement.md §4.1).
    Optional<Passenger> findByUserAccountId(UUID userAccountId);
}
