package vn.unipass.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/** Composite key of {@link FraudAlertRide}: alert, ride id and ride business date. Source: docs/database/10-ai.md §4.4. */
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class FraudAlertRideId implements Serializable {

    private UUID fraudAlertId;
    private Long rideId;
    private LocalDate rideBusinessDate;
}
