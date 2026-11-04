package vn.unipass.repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.TicketRecommendation;
import vn.unipass.enums.TicketRecommendationStatus;

@Repository
public interface TicketRecommendationRepository extends JpaRepository<TicketRecommendation, UUID> {

    // The one recommendation the "xem gợi ý" screen shows (UNI-38 Q2): still ACTIVE, not past its ValidUntil.
    Optional<TicketRecommendation> findFirstByTransitAccountIdAndStatusAndValidUntilAfterOrderByGeneratedAtDesc(
            UUID transitAccountId, TicketRecommendationStatus status, OffsetDateTime now);
}
