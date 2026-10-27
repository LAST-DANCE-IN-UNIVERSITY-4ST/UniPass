package vn.unipass.constant;

import java.util.UUID;

/**
 * Demo network seed literals for UNI-15. Source: SPECS Answers Q58, Q-SEED2, Q-DEV2, Q-SYS.
 */
public final class NetworkSeedConstants {

    public static final UUID SYSTEM_USER_ID = UUID.fromString("00000000-0000-7000-8000-000000000001");
    public static final String SYSTEM_LOGIN = "system";

    public static final String ORG_FMC = "FMC";
    /** UNI-15 SPECS Q58 wrote SOXD; UNI-13 V17/StaffSeeder locked SXD - same org. */
    public static final String ORG_SOXD = "SXD";
    public static final String ORG_STC = "STC";
    public static final String ORG_TRANSERCO = "TRANSERCO";
    /** UNI-15 SPECS Q58 wrote METRO_HN; UNI-13 V17/StaffSeeder locked METRO - same org. */
    public static final String ORG_METRO_HN = "METRO";

    public static final String ROUTE_BUS_01 = "BUS_01";
    public static final String ROUTE_METRO_2A = "METRO_2A";

    public static final short MODE_BUS = 1;
    public static final short MODE_METRO = 2;

    public static final String DEVICE_GATE_M2A_01 = "GATE-M2A-01";
    public static final String DEVICE_GATE_M2A_12 = "GATE-M2A-12";
    public static final String DEVICE_BUS_VAL_01 = "BUS-VAL-01";
    public static final String DEVICE_GATE_DEMO = "GATE-DEMO";

    private NetworkSeedConstants() {}
}
