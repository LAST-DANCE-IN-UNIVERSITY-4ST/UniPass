package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.clearing.adapter.persistence.entity.MfaFactorEntity;
import vn.unipass.clearing.domain.model.FactorType;

/** Spring Data access to tblMfaFactor. Source: docs/database/01-iam-rbac.md §4.5. */
public interface MfaFactorJpaRepository extends JpaRepository<MfaFactorEntity, UUID> {

    /** Finds the account's factor of one kind (UX_tblMfaFactor_UserFactor). Source: SPECS P16. */
    Optional<MfaFactorEntity> findByUserAccountIdAndFactorType(UUID userAccountId, FactorType factorType);

    /** A verified factor of one kind sent to this address. Source: SPECS Q-A45, Q-A46. */
    Optional<MfaFactorEntity> findFirstByFactorTypeAndDestinationAndVerifiedTrue(FactorType factorType,
            String destination);
}
