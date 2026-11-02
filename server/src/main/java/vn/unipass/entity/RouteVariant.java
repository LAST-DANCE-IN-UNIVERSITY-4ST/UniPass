package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One directed version of a route. Source: docs/database/02-organization-network.md §4.6; UNI-59. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRouteVariant")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RouteVariant extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RouteVariantId", nullable = false, updatable = false)
    Integer routeVariantId;

    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Column(name = "DirectionCode", nullable = false, length = 4)
    String directionCode;

    @Column(name = "VariantName", length = 150)
    String variantName;

    @Column(name = "Version", nullable = false)
    Short version;

    @Column(name = "TotalDistanceM", nullable = false)
    Integer totalDistanceM;

    @Column(name = "ValidFrom", nullable = false)
    LocalDate validFrom;

    @Column(name = "ValidTo")
    LocalDate validTo;
}
