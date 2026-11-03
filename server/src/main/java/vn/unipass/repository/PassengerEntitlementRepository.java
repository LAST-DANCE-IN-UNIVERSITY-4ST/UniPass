package vn.unipass.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.entity.PassengerEntitlement;

public interface PassengerEntitlementRepository extends JpaRepository<PassengerEntitlement, UUID> {

    @Query(
            value = """
                    select pe.* from tblPassengerEntitlement pe
                    join tblEntitlementType et on pe.EntitlementTypeId = et.EntitlementTypeId
                    where pe.PassengerId = :passengerId and pe.ApprovalStatus = 'APPROVED'
                    and et.EntitlementClass = :entitlementClass
                    and pe.ValidFrom <= :onDate and (pe.ValidTo is null or pe.ValidTo >= :onDate)
                    """,
            nativeQuery = true)
    List<PassengerEntitlement> findActiveByPassengerAndClass(
            @Param("passengerId") UUID passengerId,
            @Param("entitlementClass") String entitlementClass,
            @Param("onDate") LocalDate onDate);

    List<PassengerEntitlement> findByPassengerIdAndApprovalStatus(UUID passengerId, String approvalStatus);
}
