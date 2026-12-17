package vn.unipass.enums;

/** Ride lifecycle. Source: docs/database/07-afc-events-rides.md §4.3. */
public enum RideStatus {
    OPEN,
    COMPLETED,
    EXIT_INFERRED,
    CANCELLED,
    DISPUTED,
    FARE_FAILED
}
