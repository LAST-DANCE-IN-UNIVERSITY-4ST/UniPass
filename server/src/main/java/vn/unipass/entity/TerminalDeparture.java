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
import java.time.LocalTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One departure from a route terminal. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblTerminalDeparture")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class TerminalDeparture extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TerminalDepartureId", nullable = false, updatable = false)
    Integer terminalDepartureId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "RouteServiceWindowId", nullable = false)
    RouteServiceWindow routeServiceWindow;

    @Column(name = "DirectionCode", nullable = false, length = 1)
    String directionCode;

    @Column(name = "TerminalName", nullable = false, length = 120)
    String terminalName;

    @Column(name = "VehicleNo", nullable = false)
    Short vehicleNo;

    @Column(name = "DepartTime", nullable = false)
    LocalTime departTime;

    @Column(name = "SortOrder", nullable = false)
    Short sortOrder;
}
