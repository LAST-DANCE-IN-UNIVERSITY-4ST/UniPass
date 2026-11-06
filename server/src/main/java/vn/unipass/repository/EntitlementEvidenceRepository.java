package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.EntitlementEvidence;

public interface EntitlementEvidenceRepository extends JpaRepository<EntitlementEvidence, Long> {

    List<EntitlementEvidence> findByPassengerEntitlementIdOrderByEvidenceIdAsc(UUID passengerEntitlementId);

    Optional<EntitlementEvidence> findByPassengerEntitlementIdAndEvidenceId(UUID passengerEntitlementId, Long evidenceId);

    long countByPassengerEntitlementId(UUID passengerEntitlementId);
}
