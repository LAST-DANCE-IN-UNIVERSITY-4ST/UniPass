package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementLine;

@Repository
public interface SettlementLineRepository extends JpaRepository<SettlementLine, Long> {

    // The lines of one run version in the order they were written (08 §4.9, UNI-66 Q11 (b)).
    List<SettlementLine> findBySettlementRunIdAndRunVersionOrderBySettlementLineId(UUID settlementRunId, Short runVersion);
}
