package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.unipass.entity.JourneyDataset;

public interface JourneyDatasetRepository extends JpaRepository<JourneyDataset, String> {

    List<JourneyDataset> findAllByOrderByCreatedAtDesc();

    boolean existsByDatasetNameIgnoreCase(String datasetName);

    long countBySourceNot(String source);
}
