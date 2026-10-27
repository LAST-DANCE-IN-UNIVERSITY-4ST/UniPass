package vn.unipass.service.calculator;

import vn.unipass.enums.FareRoundingMode;
import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * The single-ride fare formula, in integers. Source: docs/database/07-afc-events-rides.md §4.4 C and
 * docs/database/04-fare-product-catalog.md §4.2:
 * fare_milli = BaseFareVnd * 1000 + DistanceM * PerKmVnd; fare_vnd = round_by(RoundingMode, fare_milli / 1000, RoundingUnitVnd).
 * Every number comes from the fare rule; this class holds none.
 */
public final class FareCalculator {

    private static final long MILLI_PER_VND = 1000L;

    private FareCalculator() {}

    /** The fare in thousandths of a VND, also the DTi weight (07 §4.4 C). */
    public static long fareMilli(int baseFareVnd, int perKmVnd, int distanceMetres) {
        if (baseFareVnd < 0 || perKmVnd < 0 || distanceMetres < 0) {
            throw new IllegalArgumentException("Fare inputs must not be negative");
        }
        return Math.addExact(Math.multiplyExact((long) baseFareVnd, MILLI_PER_VND), Math.multiplyExact((long) distanceMetres, perKmVnd));
    }

    /**
     * The fare in VND. NONE cuts the part below one VND (UNI-24 Q5 a). CEIL rounds up to a multiple of the unit (UP-FARE-03).
     * HALF_UP has no source rule, so it is refused instead of guessed (UNI-24 A1 a).
     */
    public static long toVnd(long fareMilli, FareRoundingMode roundingMode, int roundingUnitVnd) {
        if (fareMilli < 0 || roundingUnitVnd < 1) {
            throw new IllegalArgumentException("Fare and rounding unit must be positive");
        }
        return switch (roundingMode) {
            case NONE -> fareMilli / MILLI_PER_VND;
            case CEIL -> Math.multiplyExact(Math.ceilDiv(fareMilli, Math.multiplyExact(MILLI_PER_VND, (long) roundingUnitVnd)), (long) roundingUnitVnd);
            case HALF_UP -> throw new AppException(ErrorCode.FARE_ROUNDING_UNSUPPORTED);
        };
    }

    /** Both steps for one rule. */
    public static long fareVnd(int baseFareVnd, int perKmVnd, int distanceMetres, FareRoundingMode roundingMode, int roundingUnitVnd) {
        return toVnd(fareMilli(baseFareVnd, perKmVnd, distanceMetres), roundingMode, roundingUnitVnd);
    }
}
