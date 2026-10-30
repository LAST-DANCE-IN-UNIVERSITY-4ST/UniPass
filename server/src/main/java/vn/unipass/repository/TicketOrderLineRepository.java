package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketOrderLine;

@Repository
public interface TicketOrderLineRepository extends JpaRepository<TicketOrderLine, Long> {

    // The lines of one order in line order.
    List<TicketOrderLine> findByTicketOrderIdOrderByLineNo(UUID ticketOrderId);
}
