package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.FraudAlert;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {

    List<FraudAlert> findAllByOrderByCreatedAtDesc();
}
