package vn.unipass.service.calculator;

/**
 * Estimated minutes for walking, riding and waiting, all whole minutes rounded to the nearest, at least one minute for a
 * distance above zero. Source: .vibe/UNI-91/SPECS.md §1.3, Q6, Q15, Q22.
 */
public final class TravelTimeCalculator {

    private TravelTimeCalculator() {}

    /** Minutes to walk the metres at the walking speed in metres per minute (SPECS 1.3, Q6, Q22). */
    public static int walkMinutes(int metres, int walkMetresPerMinute) {
        requireNotNegative(metres);
        if (metres == 0) {
            return 0;
        }
        return Math.max(1, roundedDivide(metres, walkMetresPerMinute));
    }

    /** Minutes a vehicle needs for the metres at an estimated speed in km/h (SPECS Q6, Q22). */
    public static int rideMinutes(int metres, int speedKmh) {
        requireNotNegative(metres);
        if (metres == 0) {
            return 0;
        }
        return Math.max(1, roundedDivide(metres * 60L, speedKmh * 1000L));
    }

    /** Estimated wait at a boarding stop: half of the headway, rounded to the nearest minute (SPECS Q15 b, Q22). */
    public static int waitMinutes(int headwayMinutes) {
        requireNotNegative(headwayMinutes);
        return roundedDivide(headwayMinutes, 2);
    }

    private static int roundedDivide(long numerator, long denominator) {
        return (int) ((2 * numerator + denominator) / (2 * denominator));
    }

    private static void requireNotNegative(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("Value must not be negative: " + value);
        }
    }
}
