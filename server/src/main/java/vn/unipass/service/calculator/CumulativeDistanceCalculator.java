package vn.unipass.service.calculator;

/**
 * Distance on a route variant from cumulative metres. Source: docs/database/02 §4.8, §6.3; SPECS §1.4.
 */
public final class CumulativeDistanceCalculator {

    private CumulativeDistanceCalculator() {}

    public static int metresBetween(int cumulativeOriginM, int cumulativeDestinationM) {
        return Math.abs(cumulativeDestinationM - cumulativeOriginM);
    }
}
