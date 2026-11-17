package vn.unipass.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.ConcessionRefundLine;

@Repository
public interface ConcessionRefundLineRepository extends JpaRepository<ConcessionRefundLine, Long> {

    /** The latest refund line of a pass: its concession price is the price the rider now bears (UNI-90 review Q4). */
    java.util.Optional<ConcessionRefundLine> findFirstByPassengerTicketIdOrderByConcessionRefundLineIdDesc(UUID passengerTicketId);

    /** Every refund line of the given passes, for the allocation to take each refund off the months it covers (UNI-90 review Q4). */
    List<ConcessionRefundLine> findByPassengerTicketIdIn(java.util.Collection<UUID> passengerTicketIds);

    /** The lines of one receipt in print order. */
    List<ConcessionRefundLine> findByConcessionRefundReceiptIdOrderByLineNo(UUID receiptId);
}
