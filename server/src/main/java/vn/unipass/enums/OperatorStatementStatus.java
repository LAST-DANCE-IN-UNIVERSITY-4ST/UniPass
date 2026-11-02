package vn.unipass.enums;

/**
 * Where an operator statement stands: confirmed or disputed by the operator, superseded by a newer run version,
 * final once the run is approved. Source: V20 CK_tblOperatorStatement_Status, docs/database/08-revenue-clearing.md §4.10.
 */
public enum OperatorStatementStatus {
    DRAFT,
    CONFIRMED,
    DISPUTED,
    SUPERSEDED,
    FINAL,
    PAYOUT_SCHEDULED,
    PAID,
    PARTIALLY_PAID
}
