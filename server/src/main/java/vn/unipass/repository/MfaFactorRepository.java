package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.MfaFactor;
import vn.unipass.enums.FactorType;

@Repository
public interface MfaFactorRepository extends JpaRepository<MfaFactor, UUID> {

    // One factor of each type per account (docs/database/01-iam-rbac.md §4.5).
    Optional<MfaFactor> findByUserAccountIdAndFactorType(UUID userAccountId, FactorType factorType);
}
