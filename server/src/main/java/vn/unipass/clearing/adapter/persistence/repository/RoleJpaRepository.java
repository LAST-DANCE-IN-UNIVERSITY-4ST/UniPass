package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.clearing.adapter.persistence.entity.RoleEntity;

/** Spring Data access to the seeded tblRole. Source: docs/database/01-iam-rbac.md §4.6. */
public interface RoleJpaRepository extends JpaRepository<RoleEntity, Short> {

    /** Finds a role and its permissions in one query. Source: 01 §4.6, §4.8. */
    @Query("select r from RoleEntity r left join fetch r.permissions where r.code = :code")
    Optional<RoleEntity> findWithPermissionsByCode(@Param("code") String code);
}
