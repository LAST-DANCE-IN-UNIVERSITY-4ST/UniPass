package vn.unipass.enums;

/**
 * When an approval policy row applies: always, or only when the run has TotalSubsidyVnd > 0 (UNI-55 Q100a).
 * Source: V20 CK_tblApprovalPolicy_AppliesWhen, docs/database/08-revenue-clearing.md §4.11.
 */
public enum ApprovalAppliesWhen {
    ALWAYS,
    HAS_SUBSIDY
}
