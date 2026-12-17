package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.EntitlementType;

public interface EntitlementTypeRepository extends JpaRepository<EntitlementType, Short> {

    Optional<EntitlementType> findByEntitlementCode(String entitlementCode);
}
