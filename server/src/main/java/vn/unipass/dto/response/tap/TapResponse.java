package vn.unipass.dto.response.tap;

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
        /** On BOARD (wallet): held amount through end of route. On ALIGHT: actual trip fare after release. */
        Long fareAmountVnd,
        /** Wallet balance after this tap (after hold on BOARD, after release on ALIGHT). */
        Long balanceVnd,
        /** On ALIGHT wallet: amount returned when alighting short of the held terminal fare; null/0 if none. */
        Long releasedAmountVnd,
        /**
         * On BOARD: route of a previous OPEN ride closed as EXIT_INFERRED (missed tap-out / full terminal fare).
         * Staff UI clears that route's pending "quét xuống" state.
         */
        Integer closedMissedRouteId) {
}
