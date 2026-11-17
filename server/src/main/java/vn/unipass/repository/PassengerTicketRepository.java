package vn.unipass.repository;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.PassengerTicket;
import vn.unipass.enums.PassengerTicketStatus;

@Repository
public interface PassengerTicketRepository extends JpaRepository<PassengerTicket, UUID> {

    /** Rows of an account in any of the given statuses, for {@link vn.unipass.service.TicketLifecycle} to pick from (UNI-31). */
    List<PassengerTicket> findByTransitAccountIdAndStatusIn(UUID transitAccountId, Collection<PassengerTicketStatus> statuses);

    /**
     * Tickets of an account that a late-approved concession may refund: standard class (also one refunded before for a lower
     * concession, UNI-90 review Q4), bought in the window [from, to]. The service then keeps the month passes only (UNI-90 SPECS 4b R1, R3).
     */
    @org.springframework.data.jpa.repository.Query("select t from PassengerTicket t where t.transitAccountId = :accountId "
            + "and t.status in :statuses and t.riderClassApplied = :riderClass "
            + "and t.purchasedAt >= :from and t.purchasedAt <= :to order by t.purchasedAt")
    List<PassengerTicket> findRefundCandidates(@org.springframework.data.repository.query.Param("accountId") UUID accountId,
            @org.springframework.data.repository.query.Param("statuses") Collection<PassengerTicketStatus> statuses,
            @org.springframework.data.repository.query.Param("riderClass") vn.unipass.enums.RiderClass riderClass,
            @org.springframework.data.repository.query.Param("from") OffsetDateTime from,
            @org.springframework.data.repository.query.Param("to") OffsetDateTime to);

    /** One page of an account's own purchased tickets, newest first, for "my tickets" (UNI-72 Q1). */
    Page<PassengerTicket> findByTransitAccountIdOrderByPurchasedAtDesc(UUID transitAccountId, Pageable pageable);

    /**
     * Tickets activated at or before asOf and in one of the given statuses, for {@link vn.unipass.service.SalesQuery} to
     * hand to the allocation job (UNI-32 §1.B3: ACTIVE/EXHAUSTED/EXPIRED only, never ISSUED, CANCELLED or REFUNDED,
     * review F3).
     */
    List<PassengerTicket> findByActivatedAtIsNotNullAndActivatedAtLessThanEqualAndStatusIn(OffsetDateTime asOf,
            Collection<PassengerTicketStatus> statuses);
}
