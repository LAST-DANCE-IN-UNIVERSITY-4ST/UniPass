package vn.unipass.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.FraudAlert;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {

    Page<FraudAlert> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<FraudAlert> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    // Alerts of one operator organization; the REGULATOR uses the two methods above (SPECS Q54, Q72a).
    Page<FraudAlert> findByOrganizationIdOrderByCreatedAtDesc(Integer organizationId, Pageable pageable);

    Page<FraudAlert> findByOrganizationIdAndStatusOrderByCreatedAtDesc(Integer organizationId, String status, Pageable pageable);

    List<FraudAlert> findByFraudAlertIdIn(Collection<UUID> fraudAlertIds);

    List<FraudAlert> findByFareMediumIdInAndStatusIn(Collection<UUID> fareMediumIds, Collection<String> statuses);
}
