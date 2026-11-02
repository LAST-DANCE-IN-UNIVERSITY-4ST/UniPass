package vn.unipass.enums;

/**
 * Price class the applicant claims on a physical card request. Three values, unlike {@link RiderClass} (two) — not reused.
 * Source: V08 CK_tblPhysicalCardRequest_Class.
 */
public enum RequestedRiderClass {
    STANDARD,
    PRIORITY,
    FREE
}
