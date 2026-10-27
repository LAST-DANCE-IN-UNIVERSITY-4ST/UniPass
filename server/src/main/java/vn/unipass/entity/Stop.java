package vn.unipass.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;
import vn.unipass.enums.StopStatus;
import vn.unipass.enums.ZoneCode;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "tblStop")
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Stop extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "StopId")
    Integer stopId;

    @Column(name = "StopCode", nullable = false, unique = true, length = 30)
    String stopCode;

    @Column(name = "StopName", nullable = false, length = 200)
    String stopName;

    @Enumerated(EnumType.STRING)
    @Column(name = "ZoneCode", nullable = false, length = 12)
    ZoneCode zoneCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "Status", nullable = false, length = 10)
    StopStatus status;
}
