package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.unipass.enums.OrderChannel;
import vn.unipass.enums.TicketOrderStatus;

/**
 * One ticket order. The id is assigned by the code, because the order number and the lines refer to it before the row is written.
 * Source: V08 tblTicketOrder, docs/database/06-ticket-sales.md §4.2.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTicketOrder")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketOrder extends BaseEntity {

    @Id
    @Column(name = "TicketOrderId", nullable = false, updatable = false)
    UUID ticketOrderId;

    @Column(name = "OrderNo", nullable = false, length = 30)
    String orderNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "Channel", nullable = false, length = 15)
    OrderChannel channel;

    @Column(name = "BuyerTransitAccountId")
    UUID buyerTransitAccountId;

    @Column(name = "HolderPassengerId")
    UUID holderPassengerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 20)
    TicketOrderStatus status;

    // char(3) in V08: the CHAR type code keeps schema validation (ddl-auto=validate) satisfied.
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "CurrencyCode", nullable = false, length = 3)
    String currencyCode;

    @Column(name = "SubtotalVnd", nullable = false)
    Long subtotalVnd;

    @Column(name = "DiscountVnd", nullable = false)
    Long discountVnd;

    @Column(name = "TotalAmountVnd", nullable = false)
    Long totalAmountVnd;

    @Column(name = "PaidAmountVnd", nullable = false)
    Long paidAmountVnd;

    @Column(name = "PlacedAt", nullable = false)
    OffsetDateTime placedAt;

    @Column(name = "PaidAt")
    OffsetDateTime paidAt;

    @Column(name = "IssuedAt")
    OffsetDateTime issuedAt;

    @Column(name = "IdempotencyKey", nullable = false, length = 80)
    String idempotencyKey;
}
