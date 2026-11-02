package vn.unipass.dto.response.tap;

import lombok.Builder;
import vn.unipass.enums.RideStatus;
import vn.unipass.enums.TapResultCode;

/** Gate tap result. Source: srs-07; UNI-100. */
@Builder
public record TapResponse(
        boolean allowed,
        TapResultCode resultCode,
        String denyReason,
        Long tapEventId,
        Long rideId,
        RideStatus rideStatus,
        Long fareAmountVnd,
        Long balanceVnd) {
}
