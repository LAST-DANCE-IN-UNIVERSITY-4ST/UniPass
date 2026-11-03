package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.Stop;

public interface StopRepository extends JpaRepository<Stop, Integer> {

    Optional<Stop> findByStopCode(String stopCode);

    boolean existsByStopCode(String stopCode);
}
