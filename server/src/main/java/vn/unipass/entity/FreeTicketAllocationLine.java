package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

/**
 * The share of one month's free-ticket revenue that goes to one route and its operator, split by the DTi weight of the free rides
 * on the route (UNI-99 Q9). Paid by the state (STATE_SUBSIDY). Source: V57 tblFreeTicketAllocationLine,
 * docs/database/08-revenue-clearing.md §4.6.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblFreeTicketAllocationLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FreeTicketAllocationLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "FreeTicketAllocationLineId", nullable = false, updatable = false)
    Long freeTicketAllocationLineId;

    @Column(name = "FreeTicketMonthlyCalcId", nullable = false)
    UUID freeTicketMonthlyCalcId;

    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "BoardingsCount", nullable = false)
    Integer boardingsCount;

    @Column(name = "TotalDistanceM", nullable = false)
    Long totalDistanceM;

    // Sum of FareWeightMilli of the free rides on the route.
    @Column(name = "WeightMilli", nullable = false)
    Long weightMilli;

    @Column(name = "AllocatedAmountVnd", nullable = false)
    Long allocatedAmountVnd;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;
}
