package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.AiModelRegistry;

@Repository
public interface AiModelRegistryRepository extends JpaRepository<AiModelRegistry, Integer> {

    Optional<AiModelRegistry> findByModelCodeAndStatus(String modelCode, String status);

    List<AiModelRegistry> findByModelCodeOrderByModelIdDesc(String modelCode);

    List<AiModelRegistry> findByModelCodeAndStatusOrderByModelIdAsc(String modelCode, String status);

    /** Next ModelId from SEQ_AiModelRegistryModelId (V52); the column itself is not generated. */
    @Query(value = "select nextval('SEQ_AiModelRegistryModelId')", nativeQuery = true)
    long nextModelId();
}
