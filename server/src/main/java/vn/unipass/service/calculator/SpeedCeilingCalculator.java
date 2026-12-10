package vn.unipass.service.calculator;

import vn.unipass.domain.guard.GuardMode;

/** Speed ceiling that makes a pair of taps impossible: metro 80, bus 70, a mixed pair uses the higher one. Source: SPECS Q5 (a), Q32. */
public final class SpeedCeilingCalculator {

    private SpeedCeilingCalculator() {
    }

    /** Ceiling in km/h for two taps; a pair of different modes takes the larger ceiling so it raises fewer false alarms. Source: SPECS Q32. */
    public static int ceilingKmh(GuardMode first, GuardMode second, int busCeilingKmh, int metroCeilingKmh) {
        int firstCeiling = first == GuardMode.METRO ? metroCeilingKmh : busCeilingKmh;
        int secondCeiling = second == GuardMode.METRO ? metroCeilingKmh : busCeilingKmh;
        return Math.max(firstCeiling, secondCeiling);
    }
}
