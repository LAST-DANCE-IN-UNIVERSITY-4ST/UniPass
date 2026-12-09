package vn.unipass.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.FreeTicketAllocationLine;

@Repository
public interface FreeTicketAllocationLineRepository extends JpaRepository<FreeTicketAllocationLine, Long> {
}
