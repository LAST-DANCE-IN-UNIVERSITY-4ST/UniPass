package vn.unipass.domain.ride;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;
import vn.unipass.enums.CoverageType;
import vn.unipass.enums.PaymentClass;
import vn.unipass.enums.RideFareStatus;
import vn.unipass.enums.RideStatus;

/** One row of tblRide. Source: docs/database/07-afc-events-rides.md §4.3. */
public record RideRecord(
        long rideId,
        LocalDate businessDate,
        Long tapInId,
        LocalDate tapInBusinessDate,
        Long tapOutId,
        LocalDate tapOutBusinessDate,
        UUID fareMediumId,
        UUID transitAccountId,
        UUID passengerId,
        UUID passengerTicketId,
        CoverageType coverageType,
        int routeId,
        Integer routeVariantId,
        int organizationId,
        short modeId,
        Integer originStopId,
        Integer destinationStopId,
        OffsetDateTime boardedAt,
        OffsetDateTime alightedAt,
        Integer distanceM,
        String distanceSource,
        boolean exitInferred,
        Integer fareRuleId,
        Integer baseFareVnd,
        Integer perKmVnd,
        PaymentClass paymentClass,
        Long heldAmountVnd,
        Long releasedAmountVnd,
        Long fareAmountVnd,
        Long fareWeightMilli,
        RideStatus status,
        RideFareStatus fareStatus) {
}
