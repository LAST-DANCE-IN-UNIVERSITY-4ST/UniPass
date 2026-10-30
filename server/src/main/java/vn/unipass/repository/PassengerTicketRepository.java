package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PassengerTicket;

@Repository
public interface PassengerTicketRepository extends JpaRepository<PassengerTicket, UUID> {
}
