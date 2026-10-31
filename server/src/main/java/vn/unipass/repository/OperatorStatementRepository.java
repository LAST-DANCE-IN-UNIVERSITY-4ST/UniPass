package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.OperatorStatement;

@Repository
public interface OperatorStatementRepository extends JpaRepository<OperatorStatement, UUID> {
}
