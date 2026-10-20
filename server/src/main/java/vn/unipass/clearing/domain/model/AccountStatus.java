package vn.unipass.clearing.domain.model;

/** Account status. The 15-minute lock uses LockedUntil, not LOCKED (SPECS P7). Source: docs/database/01-iam-rbac.md §4.1. */
public enum AccountStatus {
    PENDING,
    ACTIVE,
    LOCKED,
    DISABLED
}
