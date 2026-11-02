package vn.unipass.repository;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketRecommendation;

@Repository
public interface TicketRecommendationRepository extends JpaRepository<TicketRecommendation, UUID> {
}
