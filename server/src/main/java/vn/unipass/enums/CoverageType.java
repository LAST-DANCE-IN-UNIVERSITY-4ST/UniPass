package vn.unipass.enums;

/** How a ride is paid. Source: docs/database/07-afc-events-rides.md §4.3 CK_tblRide_Coverage. */
public enum CoverageType {
    STORED_VALUE,
    TIME_PASS,
    SINGLE_TICKET,
    FREE_ENTITLEMENT,
    UNPAID
}
