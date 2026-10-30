package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.RiderClass;

/**
 * One price of a ticket product for a rider class, read only. Source: docs/database/04-fare-product-catalog.md §4.5.
 * ValidDuring (daterange) is not mapped: the date filter runs in SQL, see TicketPriceRepository.
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTicketPrice")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketPrice extends BaseEntity {

    @Id
    @Column(name = "TicketPriceId", nullable = false, updatable = false)
    Integer ticketPriceId;

    @Column(name = "TicketProductId", nullable = false)
    Integer ticketProductId;

    @Enumerated(EnumType.STRING)
    @Column(name = "RiderClass", nullable = false, length = 10)
    RiderClass riderClass;

    @Column(name = "PriceVnd", nullable = false)
    Long priceVnd;

    // The legal basis of the price; copied onto every ticket sold at this price (06 §4.4, UNI-30).
    @Column(name = "LegalDocumentId", nullable = false)
    Integer legalDocumentId;
}
