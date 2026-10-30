package vn.unipass.enums;

/** Status of an issued ticket. Source: V08 CK_tblPassengerTicket_Status, docs/database/06-ticket-sales.md §4.4. */
public enum PassengerTicketStatus {
    ISSUED,
    ACTIVE,
    EXHAUSTED,
    EXPIRED,
    CANCELLED,
    REFUNDED
}
