package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PhysicalCardRequest;

@Repository
public interface PhysicalCardRequestRepository extends JpaRepository<PhysicalCardRequest, UUID> {
}
