package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One stop on a published bus direction. Display only. Source: docs/database/02-organization-network.md §7. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblPublishedRouteStop")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PublishedRouteStop extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PublishedRouteStopId", nullable = false, updatable = false)
    Integer publishedRouteStopId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "RouteServiceWindowId", nullable = false)
    RouteServiceWindow routeServiceWindow;

    @Column(name = "DirectionCode", nullable = false, length = 1)
    String directionCode;

    @Column(name = "SortOrder", nullable = false)
    Short sortOrder;

    @Column(name = "StopName", nullable = false, length = 200)
    String stopName;

    @Column(name = "Latitude", nullable = false, precision = 9, scale = 6)
    BigDecimal latitude;

    @Column(name = "Longitude", nullable = false, precision = 9, scale = 6)
    BigDecimal longitude;
}
