package vn.unipass.enums;

/** Fare outcome on a ride. Source: docs/database/07-afc-events-rides.md §4.3. */
public enum RideFareStatus {
    PENDING,
    CHARGED,
    COVERED_BY_PASS,
    COVERED_BY_FREE,
    WAIVED,
    FAILED
}
