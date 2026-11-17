package vn.unipass.enums;

/** Why a recommendation holds no journey; NONE when it does (UNI-91 D4). */
public enum JourneyEmptyReason {
    NONE,
    NO_NEARBY_ORIGIN_STOP,
    NO_NEARBY_DESTINATION_STOP,
    NOT_CONNECTED
}
