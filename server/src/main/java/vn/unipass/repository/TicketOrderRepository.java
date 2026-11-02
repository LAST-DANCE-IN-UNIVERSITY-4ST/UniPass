package vn.unipass.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketOrder;

@Repository
public interface TicketOrderRepository extends JpaRepository<TicketOrder, UUID> {

    // Locks the order row until the transaction ends, so two payments with different keys for one order run one after the other (UNI-30 D4).
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from TicketOrder o where o.ticketOrderId = :id")
    Optional<TicketOrder> findByIdForUpdate(@Param("id") UUID ticketOrderId);
}
