package vn.unipass.clearing.adapter.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import vn.unipass.clearing.adapter.persistence.entity.RoleEntity;
import vn.unipass.clearing.adapter.persistence.entity.UserRoleEntity;
import vn.unipass.clearing.adapter.persistence.mapper.IamPersistenceMapper;
import vn.unipass.clearing.application.port.RoleStore;
import vn.unipass.clearing.domain.model.AuditStamp;
import vn.unipass.clearing.domain.model.RoleDefinition;
import vn.unipass.clearing.domain.model.RoleGrant;

/** RoleStore over JPA. Source: docs/database/01-iam-rbac.md §4.6, §4.9. */
@Component
public class JpaRoleStore implements RoleStore {

    private final RoleJpaRepository roleRepository;
    private final UserRoleJpaRepository userRoleRepository;

    /** Wires the Spring Data repositories. Source: 01 §4.6, §4.9. */
    public JpaRoleStore(RoleJpaRepository roleRepository, UserRoleJpaRepository userRoleRepository) {
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /** Finds a seeded role with its permissions. Source: 01 §4.6. */
    @Override
    public Optional<RoleDefinition> findByCode(String roleCode) {
        return roleRepository.findWithPermissionsByCode(roleCode).map(IamPersistenceMapper::toDomain);
    }

    /** All grants of an account in one query. Source: 01 §6 step 1, SPECS P20. */
    @Override
    public List<RoleGrant> findGrants(UUID userAccountId) {
        return userRoleRepository.findWithRolesByUserAccountId(userAccountId).stream()
                .map(IamPersistenceMapper::toDomain)
                .toList();
    }

    /** Inserts the grant row. Source: 01 §4.9, UP-IAM-15. */
    @Override
    public void grant(UUID userAccountId, RoleGrant grant, UUID grantedBy, AuditStamp stamp) {
        RoleEntity role = roleRepository.getReferenceById(grant.role().id());
        userRoleRepository.save(new UserRoleEntity(userAccountId, role, grant.organizationId().orElse(null),
                grant.validFrom(), grant.validTo().orElse(null), grantedBy, stamp.at(), stamp.actor()));
    }
}
