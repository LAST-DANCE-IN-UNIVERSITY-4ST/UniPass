package vn.unipass.repository;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.ConcessionRefundReceipt;

@Repository
public interface ConcessionRefundReceiptRepository extends JpaRepository<ConcessionRefundReceipt, UUID> {

    /** The receipt only when it belongs to the passenger, so another rider never reads it (UNI-90 R9). */
    Optional<ConcessionRefundReceipt> findByConcessionRefundReceiptIdAndPassengerId(UUID receiptId, UUID passengerId);

    /** The receipt of one approval, used to stop a second refund for the same approval (UNI-90 R10). */
    boolean existsByPassengerEntitlementId(UUID passengerEntitlementId);
}
