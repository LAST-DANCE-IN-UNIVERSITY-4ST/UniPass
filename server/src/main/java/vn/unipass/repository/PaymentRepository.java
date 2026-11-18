package vn.unipass.repository;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Payment;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    // The payment a gateway call is about, found by the reference we sent (UX_tblPayment_Provider, UNI-79).
    Optional<Payment> findByProviderCodeAndProviderTxnId(String providerCode, String providerTxnId);

    // A wallet's payments of one purpose and status through one provider, newest first (UNI-83 Q5).
    List<Payment> findByTransitAccountIdAndPurposeAndProviderCodeAndStatusOrderByCreatedAtDesc(UUID transitAccountId,
            PaymentPurpose purpose, String providerCode, PaymentStatus status);

    // Gateway top-ups still PENDING since `since`, oldest first, for the background check (UNI-83). A row whose order code is
    // not set yet (the placeholder "pending-...") is skipped.
    @Query("select p from Payment p where p.providerCode = :provider and p.purpose = :purpose and p.status = :status "
            + "and p.createdAt > :since and p.providerTxnId not like 'pending-%' order by p.createdAt asc")
    List<Payment> findOpenGatewayTopUps(@Param("provider") String provider, @Param("purpose") PaymentPurpose purpose,
            @Param("status") PaymentStatus status, @Param("since") OffsetDateTime since, Pageable page);

    // Same rows as above, newest first, so the recheck of FAILED orders reaches the most recent ones within the batch (UNI-83 F1).
    @Query("select p from Payment p where p.providerCode = :provider and p.purpose = :purpose and p.status = :status "
            + "and p.createdAt > :since and p.providerTxnId not like 'pending-%' order by p.createdAt desc")
    List<Payment> findOpenGatewayTopUpsNewestFirst(@Param("provider") String provider, @Param("purpose") PaymentPurpose purpose,
            @Param("status") PaymentStatus status, @Param("since") OffsetDateTime since, Pageable page);

    // Locks the row so an IPN and a Return call cannot both credit the wallet for one payment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.paymentId = :paymentId")
    Optional<Payment> findByIdForUpdate(@Param("paymentId") UUID paymentId);
}
