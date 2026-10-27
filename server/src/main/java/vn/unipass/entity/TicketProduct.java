package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One ticket product, read only. Source: docs/database/04-fare-product-catalog.md §4.4. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTicketProduct")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TicketProduct extends BaseEntity {

    @Id
    @Column(name = "TicketProductId", nullable = false, updatable = false)
    Integer ticketProductId;

    @Column(name = "ProductCode", nullable = false, length = 40)
    String productCode;

    @Column(name = "AllowsPriorityPrice", nullable = false)
    Boolean allowsPriorityPrice;

    @Column(name = "IsActive", nullable = false)
    Boolean isActive;
}
