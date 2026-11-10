package vn.unipass.domain.ride;

import java.time.LocalDate;
import vn.unipass.enums.RideStatus;

/** Route and stop names of one ride, for a wallet line. No fare figures. Source: tblRide, tblRoute, tblStop. */
public record RidePlace(long rideId, LocalDate businessDate, RideStatus status, String routeName, String boardingStopName,
        String alightingStopName) {
}
