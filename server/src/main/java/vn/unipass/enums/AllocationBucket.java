package vn.unipass.enums;

/**
 * Where the money of one allocation window goes. P0 settles only ROUTE_PRORATA; an UNALLOCATED_POOL window is taken by the
 * run without a line, and DIRECT_SCOPE_ROUTE is not built (UNI-66 Q1). Source: V11 CK_tblPassAllocation_Bucket,
 * docs/database/08-revenue-clearing.md §4.3.
 */
public enum AllocationBucket {
    ROUTE_PRORATA,
    DIRECT_SCOPE_ROUTE,
    UNALLOCATED_POOL
}
