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

/** One published train departure at a station. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblMetroStationDeparture")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MetroStationDeparture extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MetroStationDepartureId", nullable = false, updatable = false)
    Integer metroStationDepartureId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MetroStationSnapshotId", nullable = false)
    MetroStationSnapshot station;

    @Column(name = "DayType", nullable = false, length = 10)
    String dayType;

    @Column(name = "DirectionCode", nullable = false, length = 10)
    String directionCode;

    @Column(name = "DepartTime", nullable = false)
    LocalTime departTime;

    @Column(name = "ArriveTime")
    LocalTime arriveTime;

    @Column(name = "DwellSeconds")
    Integer dwellSeconds;

    @Column(name = "OriginName", length = 120)
    String originName;

    @Column(name = "DestName", length = 120)
    String destName;

    @Column(name = "SortOrder", nullable = false)
    Integer sortOrder;
}
