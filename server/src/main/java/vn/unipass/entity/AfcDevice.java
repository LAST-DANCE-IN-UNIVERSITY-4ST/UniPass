package vn.unipass.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** AFC device at a stop or on a vehicle. Source: docs/database/02-organization-network.md §4.11; UNI-59. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblAfcDevice")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class AfcDevice extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DeviceId", nullable = false, updatable = false)
    Integer deviceId;

    @Column(name = "DeviceSerial", nullable = false, length = 50)
    String deviceSerial;

    @Column(name = "DeviceType", nullable = false, length = 15)
    String deviceType;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "StopId")
    Integer stopId;

    @Column(name = "VehicleId")
    Integer vehicleId;

    /** BOARDING or ALIGHTING for a reader on a bus door; null for a gate at a stop. Source: UNI-90 U3. */
    @Column(name = "DoorRole", length = 10)
    String doorRole;

    @Column(name = "FirmwareVersion", length = 20)
    String firmwareVersion;

    @Column(name = "ClockOffsetSeconds", nullable = false)
    Integer clockOffsetSeconds;

    @Column(name = "LastHeartbeatAt")
    OffsetDateTime lastHeartbeatAt;

    @Column(name = "Status", nullable = false, length = 12)
    String status;
}
