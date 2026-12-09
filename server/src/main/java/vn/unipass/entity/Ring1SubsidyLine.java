package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.CreationTimestamp;

/**
 * The Ring 1 subsidy of one route and its operator for one month: the sum of the electronic fares of the waived rides on the route.
 * Source: V57 tblRing1SubsidyLine; UNI-99 SPECS Q3a, Q3b-3.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRing1SubsidyLine")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Ring1SubsidyLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "Ring1SubsidyLineId", nullable = false, updatable = false)
    Long ring1SubsidyLineId;

    @Column(name = "Ring1SubsidyCalcId", nullable = false)
    UUID ring1SubsidyCalcId;

    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "RidesCount", nullable = false)
    Integer ridesCount;

    @Column(name = "TotalDistanceM", nullable = false)
    Long totalDistanceM;

    @Column(name = "AllocatedAmountVnd", nullable = false)
    Long allocatedAmountVnd;

    @CreationTimestamp
    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;
}
