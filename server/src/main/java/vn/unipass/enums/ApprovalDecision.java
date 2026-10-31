package vn.unipass.enums;

/** A REJECTED decision needs a comment (UNI-55 Q84). Source: V11 CK_tblSettlementApproval_Decision, docs/database/08-revenue-clearing.md §4.12. */
public enum ApprovalDecision {
    APPROVED,
    REJECTED
}
