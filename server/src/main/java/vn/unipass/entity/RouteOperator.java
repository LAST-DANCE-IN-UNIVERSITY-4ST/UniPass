package vn.unipass.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Operator of a route in a validity window. Source: docs/database/02-organization-network.md §4.5; UNI-59. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRouteOperator")
@IdClass(RouteOperatorId.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RouteOperator extends BaseEntity {

    @Id
    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Id
    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Id
    @Column(name = "ValidFrom", nullable = false)
    LocalDate validFrom;

    @Column(name = "ValidTo")
    LocalDate validTo;

    @Column(name = "ShareRatio", nullable = false, precision = 5, scale = 4)
    BigDecimal shareRatio;

    @Column(name = "OperatorRole", nullable = false, length = 15)
    String operatorRole;
}
