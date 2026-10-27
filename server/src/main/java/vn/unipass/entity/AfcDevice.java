package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.DeviceStatus;
import vn.unipass.enums.DeviceType;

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
    @Column(name = "DeviceId")
    Integer deviceId;

    @Column(name = "DeviceSerial", nullable = false, unique = true, length = 50)
    String deviceSerial;

    @Enumerated(EnumType.STRING)
    @Column(name = "DeviceType", nullable = false, length = 15)
    DeviceType deviceType;

    @Column(name = "OrganizationId", nullable = false)
    Integer organizationId;

    @Column(name = "StopId")
    Integer stopId;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 12)
    DeviceStatus status;
}
