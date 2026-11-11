package vn.unipass.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One operating metro line from the public Hanoi Metro site. Source: docs/database/02-organization-network.md §7, 2026-11-11. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblMetroLineSnapshot")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class MetroLineSnapshot extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "MetroLineSnapshotId", nullable = false, updatable = false)
    Integer metroLineSnapshotId;

    @Column(name = "LineCode", nullable = false, length = 10)
    String lineCode;

    @Column(name = "LineName", nullable = false, length = 200)
    String lineName;

    @Column(name = "OperatingHoursText", length = 40)
    String operatingHoursText;

    @Column(name = "Status", nullable = false, length = 20)
    String status;

    @Column(name = "SourceUrl", nullable = false, length = 500)
    String sourceUrl;

    @Column(name = "FetchedOn", nullable = false)
    LocalDate fetchedOn;
}
