package vn.unipass.constant;

public final class FareConstants {

    private FareConstants() {}

    // Bus formula: 3,000 + 450 * km
    public static final long BUS_FLAG_FALL_VND = 3000L;
    public static final long BUS_PER_KM_VND = 450L;

    // Metro formula: 8,000 + 850 * km
    public static final long METRO_FLAG_FALL_VND = 8000L;
    public static final long METRO_PER_KM_VND = 850L;

    // Cash bus rounding
    public static final long CASH_BUS_ROUND_UNIT_VND = 1000L;

    // Locked sample values
    public static final long METRO_S1_TO_S2_VND = 8595L;
    public static final long METRO_S1_TO_S12_VND = 18625L;
    public static final long CASH_BUS_1KM_VND = 4000L;
}
