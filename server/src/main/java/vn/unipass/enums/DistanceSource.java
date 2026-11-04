package vn.unipass.enums;

/** How ride distance was derived. Source: docs/database/07-afc-events-rides.md §4.3. */
public enum DistanceSource {
    TAP_PAIR,
    TERMINAL_DEFAULT,
    GPS_ESTIMATE,
    MATRIX,
    MANUAL
}
