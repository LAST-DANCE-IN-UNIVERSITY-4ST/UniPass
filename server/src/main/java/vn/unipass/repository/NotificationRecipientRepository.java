package vn.unipass.repository;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.domain.notification.ApproverCandidate;
import vn.unipass.entity.UserRole;
import vn.unipass.enums.UserAccountStatus;

/** Reads the staff grants that may approve a settlement step; read-only, used by the notification recipient resolver. Source: 08 §4.12 mục 2; UNI-81 B15. */
@Repository
public interface NotificationRecipientRepository extends JpaRepository<UserRole, Long> {

    /** Every grant of the given role codes with the organization type of the staff holding it; validity is filtered by the calculator. Source: UNI-81 B15. */
    @Query("select new vn.unipass.domain.notification.ApproverCandidate(ur.userAccountId, r.roleCode, o.organizationType, ur.validFrom, ur.validTo)"
            + " from UserRole ur join ur.role r, Staff s, Organization o"
            + " where s.staffId = ur.userAccountId and o.organizationId = s.organizationId and r.roleCode in :roleCodes")
    List<ApproverCandidate> findCandidates(@Param("roleCodes") Collection<String> roleCodes);

    /** The grants of every role that carries the permission, held by staff whose account is in the given status. Source: UNI-81 B15; V32 permission split. */
    @Query("select new vn.unipass.domain.notification.ApproverCandidate(ur.userAccountId, r.roleCode, o.organizationType, ur.validFrom, ur.validTo)"
            + " from UserRole ur join ur.role r join r.permissions p, Staff s, Organization o, UserAccount a"
            + " where p.permissionCode = :permissionCode and s.staffId = ur.userAccountId and o.organizationId = s.organizationId"
            + " and a.userAccountId = ur.userAccountId and a.status = :status")
    List<ApproverCandidate> findPermissionHolders(@Param("permissionCode") String permissionCode, @Param("status") UserAccountStatus status);

    /** Like findPermissionHolders, limited to the staff of one organization. Source: UNI-81 B15; srs-08 (the operations center side). */
    @Query("select new vn.unipass.domain.notification.ApproverCandidate(ur.userAccountId, r.roleCode, o.organizationType, ur.validFrom, ur.validTo)"
            + " from UserRole ur join ur.role r join r.permissions p, Staff s, Organization o, UserAccount a"
            + " where p.permissionCode = :permissionCode and s.staffId = ur.userAccountId and o.organizationId = s.organizationId"
            + " and s.organizationId = :organizationId and a.userAccountId = ur.userAccountId and a.status = :status")
    List<ApproverCandidate> findPermissionHoldersInOrganization(@Param("permissionCode") String permissionCode,
            @Param("organizationId") Integer organizationId, @Param("status") UserAccountStatus status);

    /** The grants of one role held by staff of the given organizations. Source: srs-08 UP-CLR-13 (an accountant answers for the own organization). */
    @Query("select new vn.unipass.domain.notification.ApproverCandidate(ur.userAccountId, r.roleCode, o.organizationType, ur.validFrom, ur.validTo)"
            + " from UserRole ur join ur.role r, Staff s, Organization o"
            + " where s.staffId = ur.userAccountId and o.organizationId = s.organizationId and r.roleCode = :roleCode"
            + " and s.organizationId in :organizationIds")
    List<ApproverCandidate> findCandidatesInOrganizations(@Param("roleCode") String roleCode,
            @Param("organizationIds") Collection<Integer> organizationIds);
}
