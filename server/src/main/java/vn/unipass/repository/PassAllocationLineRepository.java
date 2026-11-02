package vn.unipass.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PassAllocationLine;

@Repository
public interface PassAllocationLineRepository extends JpaRepository<PassAllocationLine, Long> {

    List<PassAllocationLine> findByPassAllocationId(UUID passAllocationId);

    /** One query for every allocation of a period, instead of one per allocation (review F5). */
    List<PassAllocationLine> findByPassAllocationIdIn(Collection<UUID> passAllocationIds);
}
