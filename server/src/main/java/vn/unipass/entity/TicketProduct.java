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

    // Group, flags and allocation method are read by the sales service (UNI-30): what may be sold, who must be named, how to allocate.
    @Column(name = "ProductGroup", nullable = false, length = 12)
    String productGroup;

    /** DAY, WEEK or MONTH; a month pass cannot be bought while a concession application is pending. Source: V06 CK_tblTicketProduct_Duration, UNI-90 SPECS 4e. */
    @Column(name = "DurationUnit", length = 6)
    String durationUnit;

    @Column(name = "ValidityDays")
    Short validityDays;

    @Column(name = "ActivationPolicy", nullable = false, length = 12)
    String activationPolicy;

    @Column(name = "RequiresScopeRoute", nullable = false)
    Boolean requiresScopeRoute;

    @Column(name = "RequiresIdentifiedHolder", nullable = false)
    Boolean requiresIdentifiedHolder;

    @Column(name = "AllocationMethod", nullable = false, length = 25)
    String allocationMethod;

    @Column(name = "AllowsPriorityPrice", nullable = false)
    Boolean allowsPriorityPrice;

    @Column(name = "IsActive", nullable = false)
    Boolean isActive;
}
