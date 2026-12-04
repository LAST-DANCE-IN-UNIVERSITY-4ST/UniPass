package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Organization;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, Integer> {

    Optional<Organization> findByOrganizationCode(String organizationCode);

    // The regulator that receives the card-rule alerts (SPECS Q60).
    Optional<Organization> findFirstByOrganizationTypeOrderByOrganizationId(String organizationType);

    // Organizations that get a statement in every run version (srs-08 UP-CLR-25, Q87).
    List<Organization> findByIsSettlementPartyTrueOrderByOrganizationCode();
}
