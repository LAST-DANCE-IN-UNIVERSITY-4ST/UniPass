package vn.unipass.enums;

/** How one window's price was placed. Source: V11 CK_tblPassAllocation_Bucket; docs/database/08-revenue-clearing.md §4.3. */
public enum AllocationBucket {
    ROUTE_PRORATA,
    DIRECT_SCOPE_ROUTE,
    UNALLOCATED_POOL
}
