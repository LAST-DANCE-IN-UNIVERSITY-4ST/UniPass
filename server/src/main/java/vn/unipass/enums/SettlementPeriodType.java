package vn.unipass.enums;

/** P0 creates only MONTHLY runs (UNI-55 Q86). Source: V11 CK_tblSettlementRun_Period, docs/database/08-revenue-clearing.md §4.8. */
public enum SettlementPeriodType {
    DAILY,
    MONTHLY
}
