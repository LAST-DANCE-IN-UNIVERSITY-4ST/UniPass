package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.UserRole;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    // All grants of an account with their role and permissions; validity is filtered in Java (srs-01 UP-IAM-09).
    @Query("select distinct ur from UserRole ur join fetch ur.role r left join fetch r.permissions"
            + " where ur.userAccountId = :userAccountId")
    List<UserRole> findWithRoleAndPermissions(@Param("userAccountId") UUID userAccountId);
}
