package vn.unipass.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.ApprovalPolicy;

@Repository
public interface ApprovalPolicyRepository extends JpaRepository<ApprovalPolicy, Short> {

    // The rows of one approval policy, step 1 first (08 §4.11).
    List<ApprovalPolicy> findByPolicyCodeOrderByStepNoAscApprovalPolicyIdAsc(String policyCode);
}
