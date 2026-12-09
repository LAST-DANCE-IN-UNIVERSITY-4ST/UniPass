package vn.unipass.service.calculator;

import vn.unipass.enums.FareRoundingMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The state-paid amount of one Ring 1 waived bus ride: the electronic fare of the stop pair, flag fall + distance × price per km
 * on the rule the ride was boarded with, never rounded up and cut below 1 VND, exactly what a wallet rider would have been
 * charged. A ride with no distance or no price is refused, never counted as 0. No Spring, no I/O.
 * Source: .vibe/UNI-99/SPECS.md Q3a, Q3b-1 (a); NQ 68/2026/NQ-HĐND Điều 8 khoản 1; FareCalculator.
 */
public final class Ring1SubsidyCalculator {

    private static final int ROUNDING_UNIT_VND = 1;

    private Ring1SubsidyCalculator() {}

    /** Fare of one waived ride from the base fare, price per km and distance recorded on the ride. */
    public static long rideSubsidyVnd(Integer baseFareVnd, Integer perKmVnd, Integer distanceM) {
        if (baseFareVnd == null || perKmVnd == null || distanceM == null) {
            throw new AppException(ErrorCode.RING1_SUBSIDY_RIDE_INCOMPLETE);
        }
        return FareCalculator.fareVnd(baseFareVnd, perKmVnd, distanceM, FareRoundingMode.NONE, ROUNDING_UNIT_VND);
    }
}
