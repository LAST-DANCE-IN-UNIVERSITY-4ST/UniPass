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

    /** EntitlementCode of every APPROVED entitlement in force on a date, in code order (UNI-91 SPECS 1.50). */
    @Query(
            value = """
                    select distinct et.EntitlementCode from tblPassengerEntitlement pe
                    join tblEntitlementType et on pe.EntitlementTypeId = et.EntitlementTypeId
                    where pe.PassengerId = :passengerId and pe.ApprovalStatus = 'APPROVED'
                    and pe.ValidFrom <= :onDate and (pe.ValidTo is null or pe.ValidTo >= :onDate)
                    order by et.EntitlementCode
                    """,
            nativeQuery = true)
    List<String> findActiveEntitlementCodes(@Param("passengerId") UUID passengerId, @Param("onDate") LocalDate onDate);

    List<PassengerEntitlement> findByPassengerIdAndApprovalStatus(UUID passengerId, String approvalStatus);

    List<PassengerEntitlement> findByPassengerIdOrderByCreatedAtDesc(UUID passengerId);

    List<PassengerEntitlement> findByApprovalStatusOrderByCreatedAtDesc(String approvalStatus);

    List<PassengerEntitlement> findAllByOrderByCreatedAtDesc();

    boolean existsByPassengerIdAndEntitlementTypeIdAndApprovalStatus(
            UUID passengerId, Short entitlementTypeId, String approvalStatus);

    /** Any PENDING application for this passenger (any entitlement type). */
    boolean existsByPassengerIdAndApprovalStatus(UUID passengerId, String approvalStatus);

    /** Active APPROVED of one type on a date — UNI-102 R1 a / docs/database/03 §4.5. */
    @Query(
            value = """
                    select exists (
                        select 1 from tblPassengerEntitlement pe
                        where pe.PassengerId = :passengerId
                          and pe.EntitlementTypeId = :entitlementTypeId
                          and pe.ApprovalStatus = 'APPROVED'
                          and pe.ValidFrom <= :onDate
                          and (pe.ValidTo is null or pe.ValidTo >= :onDate)
                    )
                    """,
            nativeQuery = true)
    boolean existsActiveApproved(
            @Param("passengerId") UUID passengerId,
            @Param("entitlementTypeId") Short entitlementTypeId,
            @Param("onDate") LocalDate onDate);
}
