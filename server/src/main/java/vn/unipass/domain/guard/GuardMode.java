package vn.unipass.domain.guard;

import vn.unipass.exception.AppException;
import vn.unipass.exception.ErrorCode;

/**
 * Transport mode of a tap, from tblTransportMode (BUS = 1, METRO = 2, V18). Each mode has its own AI Guard model and its own alerts.
 * Source: .vibe/UNI-97/SPECS.md Q5, Q32, Q53, Q58, Q70.
 */
public enum GuardMode {
    BUS((short) 1),
    METRO((short) 2);

    private final short modeId;

    GuardMode(short modeId) {
        this.modeId = modeId;
    }

    /** The tblTransportMode.ModeId of this mode. */
    public short modeId() {
        return modeId;
    }

    /** Maps ModeCode to a mode; any code other than METRO is treated as BUS, the lower ceiling. */
    public static GuardMode fromModeCode(String modeCode) {
        return "METRO".equalsIgnoreCase(modeCode) ? METRO : BUS;
    }

    /** Maps tblTransportMode.ModeId to a mode; an id that is not 1 or 2 is not a Guard mode. */
    public static GuardMode fromModeId(int modeId) {
        for (GuardMode mode : values()) {
            if (mode.modeId == modeId) {
                return mode;
            }
        }
        throw new AppException(ErrorCode.AI_GUARD_MODE_INVALID);
    }

    /** Reads BUS or METRO from a request value; anything else is a 400. */
    public static GuardMode parse(String value) {
        for (GuardMode mode : values()) {
            if (mode.name().equalsIgnoreCase(value)) {
                return mode;
            }
        }
        throw new AppException(ErrorCode.AI_GUARD_MODE_INVALID);
    }
}
