package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import vn.unipass.entity.VehicleAssignment;

public interface VehicleAssignmentRepository extends JpaRepository<VehicleAssignment, Long> {

    /** The one active shift of a vehicle (UX_tblVehicleAssignment_OneActive), locked so two logins serialize. Source: UNI-90 U1. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from VehicleAssignment a where a.vehicleId = :vehicleId and a.endAt is null")
    Optional<VehicleAssignment> lockActiveByVehicleId(@Param("vehicleId") Integer vehicleId);

    @Query("select a from VehicleAssignment a where a.vehicleId = :vehicleId and a.endAt is null")
    Optional<VehicleAssignment> findActiveByVehicleId(@Param("vehicleId") Integer vehicleId);

    List<VehicleAssignment> findByVehicleIdOrderByStartAtDesc(Integer vehicleId);
}
