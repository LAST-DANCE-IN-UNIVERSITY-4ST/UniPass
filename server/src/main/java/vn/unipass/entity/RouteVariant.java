package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.DirectionCode;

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
    @Column(name = "RouteVariantId")
    Integer routeVariantId;

    @Column(name = "RouteId", nullable = false)
    Integer routeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "DirectionCode", nullable = false, length = 4)
    DirectionCode directionCode;

    @Column(name = "Version", nullable = false)
    Short version;

    @Column(name = "TotalDistanceM", nullable = false)
    Integer totalDistanceM;

    @Column(name = "ValidFrom", nullable = false)
    LocalDate validFrom;
}
