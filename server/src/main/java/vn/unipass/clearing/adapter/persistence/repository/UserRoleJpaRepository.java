package vn.unipass.clearing.adapter.persistence.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.clearing.adapter.persistence.entity.UserRoleEntity;

/** Spring Data access to tblUserRole. Source: docs/database/01-iam-rbac.md §4.9. */
public interface UserRoleJpaRepository extends JpaRepository<UserRoleEntity, Long> {

    /** All grants of an account with role and permissions fetched in the same query. Source: 01 §6 step 1, SPECS P20. */
    @Query("""
            select distinct ur from UserRoleEntity ur
              join fetch ur.role r
              left join fetch r.permissions
             where ur.userAccountId = :accountId
            """)
    List<UserRoleEntity> findWithRolesByUserAccountId(@Param("accountId") UUID accountId);
}
