package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.Vehicle;

public interface VehicleRepository extends JpaRepository<Vehicle, Integer> {

    Optional<Vehicle> findByPlateNo(String plateNo);

    boolean existsByPlateNo(String plateNo);

    List<Vehicle> findByOrganizationIdOrderByPlateNo(Integer organizationId);
}
