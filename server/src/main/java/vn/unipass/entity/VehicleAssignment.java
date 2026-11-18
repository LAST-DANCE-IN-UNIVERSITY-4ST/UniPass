package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.*;
import lombok.experimental.FieldDefaults;

/** One shift: a vehicle running one departure of one route variant. Its id is the bus TripKey. Source: docs/database/02 §4.10; UNI-90 U1. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblVehicleAssignment")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class VehicleAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VehicleAssignmentId", nullable = false, updatable = false)
    Long vehicleAssignmentId;

    @Column(name = "VehicleId", nullable = false)
    Integer vehicleId;

    @Column(name = "RouteVariantId", nullable = false)
    Integer routeVariantId;

    @Column(name = "DriverStaffId")
    UUID driverStaffId;

    @Column(name = "DepartTime", nullable = false)
    LocalTime departTime;

    @Column(name = "StartAt", nullable = false)
    OffsetDateTime startAt;

    @Column(name = "EndAt")
    OffsetDateTime endAt;

    @Column(name = "EndReason", length = 12)
    String endReason;

    @Column(name = "Source", nullable = false, length = 15)
    String source;

    @Column(name = "CreatedAt", nullable = false, updatable = false)
    OffsetDateTime createdAt;

    /** Set when the row is deleted softly; null while it is live. The column exists on every table (V48, UNI-90). */
    @Column(name = "DeletedAt")
    OffsetDateTime deletedAt;
}
