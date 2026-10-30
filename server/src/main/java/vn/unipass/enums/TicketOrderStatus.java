package vn.unipass.enums;

/** Status of a ticket order. Source: V08 CK_tblTicketOrder_Status, docs/database/06-ticket-sales.md §4.2. */
public enum TicketOrderStatus {
    DRAFT,
    AWAITING_PAYMENT,
    PAID,
    ISSUING,
    ISSUED,
    CANCELLED,
    REFUNDED,
    PARTIAL_REFUND
}
