package vn.unipass.enums;

/**
 * Where an operator statement stands: confirmed or disputed by the operator, superseded by a newer run version,
 * final once the run is approved. AUTO_CONFIRMED is a statement the operator left unanswered past the confirm
 * deadline, counted as confirmed (UNI-73, quy-trinh-nghiep-vu-ky-duyet-sao-ke §6.2). Source: V20, V26 CK_tblOperatorStatement_Status, docs/database/08-revenue-clearing.md §4.10.
 */
public enum OperatorStatementStatus {
    DRAFT,
    CONFIRMED,
    AUTO_CONFIRMED,
    DISPUTED,
    SUPERSEDED,
    FINAL,
    PAYOUT_SCHEDULED,
    PAID,
    PARTIALLY_PAID
}
