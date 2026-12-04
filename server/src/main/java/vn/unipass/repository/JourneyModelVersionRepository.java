package vn.unipass.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import vn.unipass.entity.JourneyModelVersion;

public interface JourneyModelVersionRepository extends JpaRepository<JourneyModelVersion, String> {

    List<JourneyModelVersion> findAllByOrderByVersionNoDesc();

    Optional<JourneyModelVersion> findFirstByActiveTrue();

    boolean existsByDisplayNameIgnoreCase(String displayName);

    @Query("select coalesce(max(v.versionNo), 0) from JourneyModelVersion v")
    int maxVersionNo();
}
