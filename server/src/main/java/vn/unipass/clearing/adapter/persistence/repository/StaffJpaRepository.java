package vn.unipass.clearing.adapter.persistence.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.unipass.clearing.adapter.persistence.entity.StaffEntity;

/** Spring Data access to tblStaff and the seeded organization codes. Source: docs/database/01-iam-rbac.md §4.2, srs-01 §3.3. */
public interface StaffJpaRepository extends JpaRepository<StaffEntity, UUID> {

    /** Id of an organization by code; tblOrganization belongs to the network domain, so it is read without an entity. Source: SPECS P2. */
    @Query(value = "select OrganizationId from tblOrganization where OrganizationCode = :code", nativeQuery = true)
    Optional<Integer> findOrganizationIdByCode(@Param("code") String organizationCode);
}
