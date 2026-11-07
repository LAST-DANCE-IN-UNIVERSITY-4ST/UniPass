package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.AfcDevice;

public interface AfcDeviceRepository extends JpaRepository<AfcDevice, Integer> {

    Optional<AfcDevice> findByDeviceSerial(String deviceSerial);

    boolean existsByDeviceSerial(String deviceSerial);

    boolean existsByStopId(Integer stopId);
}
