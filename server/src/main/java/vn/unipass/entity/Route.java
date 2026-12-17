package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One transit route. Source: docs/database/02-organization-network.md §4.4; UNI-59. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRoute")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Route extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RouteId", nullable = false, updatable = false)
    Integer routeId;

    @Column(name = "RouteCode", nullable = false, length = 20)
    String routeCode;

    @Column(name = "RouteName", nullable = false, length = 200)
    String routeName;

    @Column(name = "ModeId", nullable = false)
    Short modeId;

    @Column(name = "RouteKind", nullable = false, length = 15)
    String routeKind;

    @Column(name = "IsSubsidized", nullable = false)
    Boolean isSubsidized;

    @Column(name = "OpenedDate", nullable = false)
    LocalDate openedDate;

    @Column(name = "ClosedDate")
    LocalDate closedDate;

    @Column(name = "Status", nullable = false, length = 10)
    String status;
}
