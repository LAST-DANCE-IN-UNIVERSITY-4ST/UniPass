package vn.unipass.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/** One stop or station with ZoneCode. Source: docs/database/02-organization-network.md §4.7; UNI-59 Q4. */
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
    @Column(name = "StopId", nullable = false, updatable = false)
    Integer stopId;

    @Column(name = "StopCode", nullable = false, length = 30)
    String stopCode;

    @Column(name = "StopName", nullable = false, length = 200)
    String stopName;

    @Column(name = "StopKind", nullable = false, length = 15)
    String stopKind;

    @Column(name = "ParentStopId")
    Integer parentStopId;

    @Column(name = "Latitude", nullable = false, precision = 9, scale = 6)
    BigDecimal latitude;

    @Column(name = "Longitude", nullable = false, precision = 9, scale = 6)
    BigDecimal longitude;

    @Column(name = "ZoneCode", nullable = false, length = 12)
    String zoneCode;

    @Column(name = "Status", nullable = false, length = 10)
    String status;
}
