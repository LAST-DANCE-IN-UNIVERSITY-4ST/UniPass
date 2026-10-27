package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.RouteStatus;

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
    @Column(name = "RouteId")
    Integer routeId;

    @Column(name = "RouteCode", nullable = false, unique = true, length = 20)
    String routeCode;

    @Column(name = "RouteName", nullable = false, length = 200)
    String routeName;

    @Column(name = "ModeId", nullable = false)
    Short modeId;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "IsSubsidized", nullable = false)
    Boolean isSubsidized;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 10)
    RouteStatus status;
}
