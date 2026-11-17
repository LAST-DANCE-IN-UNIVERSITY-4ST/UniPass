package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * The bill of a refund paid when a concession is approved after month passes were bought: one per approval.
 * Source: V49 tblConcessionRefundReceipt; .vibe/UNI-90/SPECS.md 4b R6, R7, R10.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblConcessionRefundReceipt")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcessionRefundReceipt extends BaseEntity {

    @Id
    @Column(name = "ConcessionRefundReceiptId", nullable = false, updatable = false)
    UUID concessionRefundReceiptId;

    @Column(name = "ReceiptNo", nullable = false, length = 30)
    String receiptNo;

    @Column(name = "PassengerId", nullable = false)
    UUID passengerId;

    @Column(name = "TransitAccountId", nullable = false)
    UUID transitAccountId;

    @Column(name = "PassengerEntitlementId", nullable = false)
    UUID passengerEntitlementId;

    @Column(name = "TotalRefundVnd", nullable = false)
    Long totalRefundVnd;

    @Column(name = "BalanceAfterVnd", nullable = false)
    Long balanceAfterVnd;

    @Column(name = "ApprovedAt", nullable = false)
    OffsetDateTime approvedAt;
}
