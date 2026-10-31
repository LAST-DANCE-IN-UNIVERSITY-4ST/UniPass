package vn.unipass.enums;

/**
 * Where a settlement run stands. LEVEL_1_APPROVED added by UNI-55 Q96; no FINALIZED (Q97).
 * Source: V20 CK_tblSettlementRun_Status, docs/database/08-revenue-clearing.md §4.8.
 */
public enum SettlementRunStatus {
    DRAFT,
    CALCULATED,
    PENDING_APPROVAL,
    LEVEL_1_APPROVED,
    APPROVED,
    REJECTED,
    PAYOUT_IN_PROGRESS,
    CLOSED,
    VOID
}
