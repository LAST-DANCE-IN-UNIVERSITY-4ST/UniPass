package vn.unipass.dto.response.tap;

import java.time.OffsetDateTime;
import lombok.Builder;
import vn.unipass.enums.RideStatus;
import vn.unipass.enums.TapResultCode;

/** Gate tap result. Source: srs-07; UNI-100. Staff screen: balance after hold/release; fare = charged trip fare. */
@Builder
public record TapResponse(
        boolean allowed,
        TapResultCode resultCode,
        String denyReason,
        Long tapEventId,
        Long rideId,
        RideStatus rideStatus,
        /** On BOARD: bus wallet held amount, 0 for pass/free, or null for metro PAYG wallet (settled on ALIGHT). On ALIGHT: actual trip fare. */
        Long fareAmountVnd,
        /** Wallet balance after this tap (after hold on BOARD, after release on ALIGHT). */
        Long balanceVnd,
        /** On ALIGHT wallet: amount returned when alighting short of the held terminal fare; null/0 if none. */
        Long releasedAmountVnd,
        /**
         * On BOARD: route of a previous OPEN ride closed as EXIT_INFERRED (missed tap-out / full terminal fare).
         * Staff UI clears that route's pending "quét xuống" state.
         */
        Integer closedMissedRouteId,
        /** Name of the route closed as a missed tap-out, when {@code closedMissedRouteId} is set. */
        String closedMissedRouteName,
        /** Fare kept on that closed ride (bus hold, or metro charge through the terminal). Null when no ride was closed. */
        Long closedMissedFareVnd,
        /** BUS or METRO when a previous open ride was closed. Null when none was closed. */
        String closedMissedMode,
        /** Timestamp recorded by the server for this tap, for the AFC toast/receipt. */
        OffsetDateTime tappedAt,
        /** STORED_VALUE, TIME_PASS, SINGLE_TICKET or FREE_ENTITLEMENT. */
        String coverageType,
        /** ProductCode of the time pass used (MULTI_DAY, MULTI_WEEK, MULTI_MONTH), or null when not a pass. */
        String ticketProductCode,
        /** Boarding stop / entry station name (used by exit gate receipt). */
        String originStopName,
        /** Alighting stop / exit station name when completed. */
        String destinationStopName,
        /** Travelled distance in metres when completed. */
        Integer distanceM,
        /** Resolved variant name / travel direction (e.g. 'Metro 2A chiều về'). */
        String routeVariantName,
        /** Name of the route of the ride, for the AFC screen (UNI-90 Q1). */
        String routeName,
        /** Stored trip key of the ride: bus SHIFT:id, metro line:direction:HH:mm, or null when no schedule applies. */
        String tripKey,
        /** Scheduled departure time (HH:mm) of the trip, for "chuyến này bắt đầu lúc mấy giờ" (UNI-90 Q1). */
        String tripDepartTime,
        /** Label of the vehicle of a bus reader (Xe 01-01), null at a gate. */
        String vehiclePlate,
        /** True for a tap-in repeated inside one trip: same ride, no new hold, no new charge (UNI-90 Q4). */
        boolean repeatTap,
        /** Application of the approved concession whose face photo the gate staff may see, or null (UNI-90 job 2). */
        java.util.UUID portraitEntitlementId,
        /** Evidence id of that face photo, fetched from /afc/portraits/{entitlementId}/{evidenceId}. */
        Long portraitEvidenceId) {
}
