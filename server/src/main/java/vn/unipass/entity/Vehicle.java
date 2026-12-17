package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** A bus or train. PlateNo is a demo label, not a real plate. Source: docs/database/02-organization-network.md §4.9; UNI-90 U1, U3. */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblVehicle")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Vehicle extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "VehicleId", nullable = false, updatable = false)
    Integer vehicleId;

    @Column(name = "PlateNo", nullable = false, length = 15)
    String plateNo;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "ModeId", nullable = false)
    Short modeId;

    @Column(name = "Status", nullable = false, length = 10)
    String status;
}
