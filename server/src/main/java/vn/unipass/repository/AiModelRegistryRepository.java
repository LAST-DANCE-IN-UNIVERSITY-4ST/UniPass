package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.AiModelRegistry;

@Repository
public interface AiModelRegistryRepository extends JpaRepository<AiModelRegistry, Integer> {

    Optional<AiModelRegistry> findByModelCodeAndStatus(String modelCode, String status);
}
