package vn.unipass.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.unipass.entity.Payment;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    // The payment a gateway call is about, found by the reference we sent (UX_tblPayment_Provider, UNI-79).
    Optional<Payment> findByProviderCodeAndProviderTxnId(String providerCode, String providerTxnId);

    // Locks the row so an IPN and a Return call cannot both credit the wallet for one payment.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.paymentId = :paymentId")
    Optional<Payment> findByIdForUpdate(@Param("paymentId") UUID paymentId);
}
