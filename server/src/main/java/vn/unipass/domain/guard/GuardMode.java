package vn.unipass.domain.guard;

/** Transport mode of a tap, from tblTransportMode.ModeCode (BUS or METRO). Source: V18; .vibe/UNI-97/SPECS.md Q5, Q32. */
public enum GuardMode {
    BUS,
    METRO;

    /** Maps ModeCode to a mode; any code other than METRO is treated as BUS, the lower ceiling. */
    public static GuardMode fromModeCode(String modeCode) {
        return "METRO".equalsIgnoreCase(modeCode) ? METRO : BUS;
    }
}
