package vn.unipass.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.enums.PassengerTicketStatus;

@Repository
public interface PassengerTicketRepository extends JpaRepository<PassengerTicket, UUID> {

    /** Rows of an account in any of the given statuses, for {@link vn.unipass.service.TicketLifecycle} to pick from (UNI-31). */
    List<PassengerTicket> findByTransitAccountIdAndStatusIn(UUID transitAccountId, Collection<PassengerTicketStatus> statuses);
}
