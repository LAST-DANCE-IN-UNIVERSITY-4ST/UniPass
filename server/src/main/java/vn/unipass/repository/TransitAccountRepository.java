package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TransitAccount;

@Repository
public interface TransitAccountRepository extends JpaRepository<TransitAccount, UUID> {

    Optional<TransitAccount> findByPassengerId(UUID passengerId);
}
