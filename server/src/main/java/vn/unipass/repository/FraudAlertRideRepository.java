package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.FraudAlertRide;
import vn.unipass.entity.FraudAlertRideId;

@Repository
public interface FraudAlertRideRepository extends JpaRepository<FraudAlertRide, FraudAlertRideId> {

    List<FraudAlertRide> findByFraudAlertId(UUID fraudAlertId);
}
