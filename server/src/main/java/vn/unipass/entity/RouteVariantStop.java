package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Stop order and cumulative metres on a variant. Source: docs/database/02-organization-network.md §4.8; UNI-59. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRouteVariantStop")
@IdClass(RouteVariantStopId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RouteVariantStop extends BaseEntity {

    @Id
    @Column(name = "RouteVariantId", nullable = false)
    Integer routeVariantId;

    @Id
    @Column(name = "SeqNo", nullable = false)
    Short seqNo;

    @Column(name = "StopId", nullable = false)
    Integer stopId;

    @Column(name = "CumulativeDistanceM", nullable = false)
    Integer cumulativeDistanceM;

    @Column(name = "IsTerminal", nullable = false)
    Boolean isTerminal;
}
