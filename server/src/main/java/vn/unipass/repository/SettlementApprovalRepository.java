package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementApproval;

@Repository
public interface SettlementApprovalRepository extends JpaRepository<SettlementApproval, Long> {
}
