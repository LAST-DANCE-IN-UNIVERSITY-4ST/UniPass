package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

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
}
