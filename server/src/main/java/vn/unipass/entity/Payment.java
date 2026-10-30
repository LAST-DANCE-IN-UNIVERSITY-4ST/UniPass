package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.PaymentDirection;
import vn.unipass.enums.PaymentMethod;
import vn.unipass.enums.PaymentPurpose;
import vn.unipass.enums.PaymentStatus;

/**
 * One payment line. A wallet top-up writes one (UNI-26 Q1 a). The id is assigned by the code because the column has no default.
 * Source: V08 tblPayment, docs/database/06-ticket-sales-payment.md.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPayment")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Payment extends BaseEntity {

    @Id
    @Column(name = "PaymentId", nullable = false, updatable = false)
    UUID paymentId;

    // The order this payment pays; empty for a wallet top-up (06 §4.5).
    @Column(name = "TicketOrderId")
    UUID ticketOrderId;

    @Column(name = "TransitAccountId")
    UUID transitAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Purpose", nullable = false, length = 20)
    PaymentPurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(name = "Method", nullable = false, length = 20)
    PaymentMethod method;

    // char(2) in V08: the CHAR type code keeps schema validation (ddl-auto=validate) satisfied.
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "Direction", nullable = false, length = 2)
    PaymentDirection direction;

    @Column(name = "AmountVnd", nullable = false)
    Long amountVnd;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 15)
    PaymentStatus status;

    @Column(name = "ProviderCode", length = 30)
    String providerCode;

    @Column(name = "ProviderTxnId", length = 80)
    String providerTxnId;

    @Column(name = "PaidAt")
    OffsetDateTime paidAt;

    @Column(name = "LedgerEntryId")
    Long ledgerEntryId;

    @Column(name = "LedgerBusinessDate")
    LocalDate ledgerBusinessDate;
}
