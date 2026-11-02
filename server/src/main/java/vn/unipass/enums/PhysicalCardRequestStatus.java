package vn.unipass.enums;

/** Status of a physical card request. Source: V08 CK_tblPhysicalCardRequest_Status, docs/database/06-ticket-sales.md §4.6. */
public enum PhysicalCardRequestStatus {
    SUBMITTED,
    APPROVED,
    REJECTED,
    PRODUCING,
    SHIPPED,
    READY_PICKUP,
    ACTIVATED
}
