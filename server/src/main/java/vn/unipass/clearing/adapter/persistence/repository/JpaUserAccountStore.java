package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.persistence.entity.UserAccountEntity;
import vn.unipass.clearing.adapter.persistence.mapper.IamPersistenceMapper;
import vn.unipass.clearing.application.port.UserAccountStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.UserAccount;

/** UserAccountStore over JPA. Source: docs/database/01-iam-rbac.md §4.1. */
@Component
public class JpaUserAccountStore implements UserAccountStore {

    private final UserAccountJpaRepository repository;

    /** Wires the Spring Data repository. Source: 01 §4.1. */
    public JpaUserAccountStore(UserAccountJpaRepository repository) {
        this.repository = repository;
    }

    /** Finds by sign-in identifier. Source: 01 §4.1. */
    @Override
    public Optional<UserAccount> findByLoginIdentifier(String loginIdentifier) {
        return repository.findByLoginIdentifier(loginIdentifier).map(IamPersistenceMapper::toDomain);
    }

    /** Finds by id. Source: 01 §3. */
    @Override
    public Optional<UserAccount> findById(UUID id) {
        return repository.findById(id).map(IamPersistenceMapper::toDomain);
    }

    /** Updates the row, or inserts it with the creation stamp. Source: 01 §3, §4.1. */
    @Override
    public void save(UserAccount account, AuditStamp stamp) {
        UserAccountEntity entity = repository.findById(account.id())
                .orElseGet(() -> new UserAccountEntity(account.id(), account.userType(), account.loginIdentifier(),
                        stamp.at(), stamp.actor()));
        IamPersistenceMapper.copy(account, entity, stamp);
        repository.save(entity);
    }
}
