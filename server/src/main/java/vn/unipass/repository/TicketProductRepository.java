package vn.unipass.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketProduct;

@Repository
public interface TicketProductRepository extends JpaRepository<TicketProduct, Integer> {

    Optional<TicketProduct> findByProductCode(String productCode);
}
