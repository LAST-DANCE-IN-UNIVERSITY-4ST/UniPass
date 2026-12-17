package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.SettlementApproval;
import vn.unipass.enums.ApprovalDecision;

@Repository
public interface SettlementApprovalRepository extends JpaRepository<SettlementApproval, Long> {

    // All decisions on a specific run version (08 §4.12 rule 6).
    List<SettlementApproval> findBySettlementRunIdAndRunVersionOrderByStepNoAscDecidedAtAsc(
            UUID settlementRunId, Short runVersion);

    // Full approval history for a run, latest version first.
    List<SettlementApproval> findBySettlementRunIdOrderByRunVersionDescStepNoAscDecidedAtAsc(
            UUID settlementRunId);

    // Checks whether an approver already decided in this run version (UP-CLR-15).
    boolean existsBySettlementRunIdAndRunVersionAndDecidedBy(
            UUID settlementRunId, Short runVersion, UUID decidedBy);

    // Checks whether a specific policy row is already APPROVED in this run version (UP-CLR-28, UX_tblSettlementApproval_Approved).
    boolean existsBySettlementRunIdAndRunVersionAndApprovalPolicyIdAndDecision(
            UUID settlementRunId, Short runVersion, Short approvalPolicyId, ApprovalDecision decision);
}
