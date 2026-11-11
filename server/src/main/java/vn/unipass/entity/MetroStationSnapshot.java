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

/** One station on a published metro line. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblMetroStationSnapshot")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MetroStationSnapshot extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MetroStationSnapshotId", nullable = false, updatable = false)
    Integer metroStationSnapshotId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "MetroLineSnapshotId", nullable = false)
    MetroLineSnapshot line;

    @Column(name = "StationSlug", nullable = false, length = 80)
    String stationSlug;

    @Column(name = "StationName", nullable = false, length = 120)
    String stationName;

    @Column(name = "SortOrder", nullable = false)
    Short sortOrder;

    @Column(name = "Address", length = 300)
    String address;

    @Column(name = "Latitude", precision = 9, scale = 6)
    BigDecimal latitude;

    @Column(name = "Longitude", precision = 9, scale = 6)
    BigDecimal longitude;

    @Column(name = "PublishedDistanceM")
    Integer publishedDistanceM;

    @Column(name = "StationType", length = 20)
    String stationType;

    @Column(name = "Status", nullable = false, length = 20)
    String status;

    @Column(name = "HoursStart")
    LocalTime hoursStart;

    @Column(name = "HoursEnd")
    LocalTime hoursEnd;

    @Column(name = "FrequencyText", length = 40)
    String frequencyText;

    @Column(name = "FrequencyMin")
    Short frequencyMin;

    @Column(name = "FrequencyMax")
    Short frequencyMax;

    @Column(name = "HasParking", nullable = false)
    Boolean hasParking;

    @Column(name = "HasElevator", nullable = false)
    Boolean hasElevator;

    @Column(name = "HasWc", nullable = false)
    Boolean hasWc;

    @Column(name = "HasWifi", nullable = false)
    Boolean hasWifi;
}
