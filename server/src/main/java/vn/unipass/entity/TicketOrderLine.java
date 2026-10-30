package vn.unipass.entity;

import jakarta.persistence.*;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.RiderClass;

/**
 * One line of an order: a product, how many, and the price fixed when the order was placed.
 * Source: V08 tblTicketOrderLine, docs/database/06-ticket-sales.md §4.3.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTicketOrderLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketOrderLine extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TicketOrderLineId", nullable = false, updatable = false)
    Long ticketOrderLineId;

    @Column(name = "TicketOrderId", nullable = false)
    UUID ticketOrderId;

    @Column(name = "LineNo", nullable = false)
    Short lineNo;

    @Column(name = "TicketProductId", nullable = false)
    Integer ticketProductId;

    // The price row the unit price came from; the proof of where the price was taken (06 §4.3).
    @Column(name = "TicketPriceId")
    Integer ticketPriceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "RiderClassApplied", nullable = false, length = 10)
    RiderClass riderClassApplied;

    @Column(name = "Quantity", nullable = false)
    Short quantity;

    @Column(name = "UnitPriceVnd", nullable = false)
    Long unitPriceVnd;

    @Column(name = "LineAmountVnd", nullable = false)
    Long lineAmountVnd;

    // The basis for PRIORITY or FREE. Empty for now: EntitlementService only answers yes or no (UNI-30 Q4).
    @Column(name = "PassengerEntitlementId")
    UUID passengerEntitlementId;
}
