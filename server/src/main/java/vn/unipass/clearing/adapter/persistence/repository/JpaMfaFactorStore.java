package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.persistence.entity.MfaFactorEntity;
import vn.unipass.clearing.adapter.persistence.mapper.IamPersistenceMapper;
import vn.unipass.clearing.application.port.MfaFactorStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.FactorType;
import vn.unipass.clearing.domain.model.MfaFactor;

/** MfaFactorStore over JPA. Source: docs/database/01-iam-rbac.md §4.5. */
@Component
public class JpaMfaFactorStore implements MfaFactorStore {

    private final MfaFactorJpaRepository repository;

    /** Wires the Spring Data repository. Source: 01 §4.5. */
    public JpaMfaFactorStore(MfaFactorJpaRepository repository) {
        this.repository = repository;
    }

    /** Finds the account's factor of one kind. Source: SPECS P16. */
    @Override
    public Optional<MfaFactor> find(UUID userAccountId, FactorType factorType) {
        return repository.findByUserAccountIdAndFactorType(userAccountId, factorType)
                .map(IamPersistenceMapper::toDomain);
    }

    /** A verified factor of one kind sent to this address. Source: SPECS Q-A45, Q-A46. */
    @Override
    public Optional<MfaFactor> findVerifiedByDestination(FactorType factorType, String destination) {
        return repository.findFirstByFactorTypeAndDestinationAndVerifiedTrue(factorType, destination)
                .map(IamPersistenceMapper::toDomain);
    }

    /** Updates the row, or inserts it with the creation stamp. Source: 01 §3, §4.5. */
    @Override
    public void save(MfaFactor factor, AuditStamp stamp) {
        MfaFactorEntity entity = repository.findById(factor.id())
                .orElseGet(() -> new MfaFactorEntity(factor.id(), factor.userAccountId(), factor.factorType(),
                        stamp.at(), stamp.actor()));
        IamPersistenceMapper.copy(factor, entity, stamp);
        repository.save(entity);
    }
}
