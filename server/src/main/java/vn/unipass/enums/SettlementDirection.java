package vn.unipass.enums;

/**
 * CR: the organization is owed the line; DR: it is deducted or owed back. Kept apart from the wallet's LedgerDirection
 * (UNI-64 Q9e). Source: V11 CK_tblSettlementLine_Direction, docs/database/08-revenue-clearing.md §4.9.
 */
public enum SettlementDirection {
    CR,
    DR
}
