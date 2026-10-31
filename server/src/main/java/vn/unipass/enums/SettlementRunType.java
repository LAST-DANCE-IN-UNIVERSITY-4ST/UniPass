package vn.unipass.enums;

/** P0 creates only REGULAR runs (UNI-55 Q88). Source: V11 CK_tblSettlementRun_Type, docs/database/08-revenue-clearing.md §4.8. */
public enum SettlementRunType {
    REGULAR,
    ADJUSTMENT
}
