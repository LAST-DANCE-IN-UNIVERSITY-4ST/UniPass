package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementLine;

@Repository
public interface SettlementLineRepository extends JpaRepository<SettlementLine, Long> {
}
