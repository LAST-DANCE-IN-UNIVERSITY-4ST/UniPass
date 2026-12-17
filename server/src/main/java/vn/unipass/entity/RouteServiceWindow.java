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
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** Operating window of one route inside a published notice. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblRouteServiceWindow")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RouteServiceWindow extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "RouteServiceWindowId", nullable = false, updatable = false)
    Integer routeServiceWindowId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "TimetableNoticeId", nullable = false)
    TimetableNotice notice;

    @Column(name = "RouteCode", nullable = false, length = 20)
    String routeCode;

    @Column(name = "RouteName", nullable = false, length = 200)
    String routeName;

    @Column(name = "TerminalAName", nullable = false, length = 120)
    String terminalAName;

    @Column(name = "TerminalBName", nullable = false, length = 120)
    String terminalBName;

    /** WGS84 of terminal A. Display only. Source: docs/database/02-organization-network.md §7. */
    @Column(name = "TerminalALatitude", precision = 9, scale = 6)
    BigDecimal terminalALatitude;

    @Column(name = "TerminalALongitude", precision = 9, scale = 6)
    BigDecimal terminalALongitude;

    /** WGS84 of terminal B. Display only. Source: docs/database/02-organization-network.md §7. */
    @Column(name = "TerminalBLatitude", precision = 9, scale = 6)
    BigDecimal terminalBLatitude;

    @Column(name = "TerminalBLongitude", precision = 9, scale = 6)
    BigDecimal terminalBLongitude;

    @Column(name = "HeadwayMinutes", length = 20)
    String headwayMinutes;

    @Column(name = "TerminalAFirst", nullable = false)
    LocalTime terminalAFirst;

    @Column(name = "TerminalALast", nullable = false)
    LocalTime terminalALast;

    @Column(name = "TerminalBFirst", nullable = false)
    LocalTime terminalBFirst;

    @Column(name = "TerminalBLast", nullable = false)
    LocalTime terminalBLast;

    @Column(name = "TripsPerDay", nullable = false)
    Integer tripsPerDay;

    @Column(name = "VehicleCount", nullable = false)
    Integer vehicleCount;
}
