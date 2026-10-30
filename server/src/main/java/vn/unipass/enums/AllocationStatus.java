package vn.unipass.enums;

/** Where an issued ticket stands in revenue allocation. Source: V08 CK_tblPassengerTicket_Allocation, docs/database/06-ticket-sales.md §4.4. */
public enum AllocationStatus {
    NOT_REQUIRED,
    PENDING,
    PROVISIONAL,
    FINALIZED,
    UNALLOCATED
}
