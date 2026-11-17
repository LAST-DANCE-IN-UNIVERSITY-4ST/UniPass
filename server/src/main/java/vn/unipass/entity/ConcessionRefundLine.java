package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * One refunded month pass on a refund bill. Unique on (ticket, entitlement), so one ticket is never refunded twice for the same approval.
 * Source: V49 tblConcessionRefundLine; .vibe/UNI-90/SPECS.md 4c.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblConcessionRefundLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ConcessionRefundLine extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ConcessionRefundLineId", nullable = false, updatable = false)
    Long concessionRefundLineId;

    @Column(name = "ConcessionRefundReceiptId", nullable = false)
    UUID concessionRefundReceiptId;

    @Column(name = "PassengerEntitlementId", nullable = false)
    UUID passengerEntitlementId;

    @Column(name = "PassengerTicketId", nullable = false)
    UUID passengerTicketId;

    @Column(name = "PaymentId")
    UUID paymentId;

    @Column(name = "LineNo", nullable = false)
    Short lineNo;

    @Column(name = "StandardPriceVnd", nullable = false)
    Long standardPriceVnd;

    @Column(name = "ConcessionPriceVnd", nullable = false)
    Long concessionPriceVnd;

    @Column(name = "DifferenceVnd", nullable = false)
    Long differenceVnd;

    @Column(name = "ValidityDays", nullable = false)
    Short validityDays;

    @Column(name = "RefundDays", nullable = false)
    Short refundDays;

    @Column(name = "EffectiveFrom", nullable = false)
    LocalDate effectiveFrom;

    @Column(name = "RefundVnd", nullable = false)
    Long refundVnd;
}
