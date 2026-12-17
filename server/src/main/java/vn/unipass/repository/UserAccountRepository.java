package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.UserAccount;

@Repository
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    // One email belongs to one account across the system; citext compares case-insensitively (srs-01 UP-IAM-26, Q80).
    Optional<UserAccount> findByLoginIdentifier(String loginIdentifier);
}
