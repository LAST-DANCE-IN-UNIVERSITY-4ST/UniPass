package vn.unipass.enums;

/** Who pays a settlement line. Source: V11 CK_tblSettlementLine_Funding, docs/database/08-revenue-clearing.md §4.9. */
public enum FundingSource {
    PASSENGER_FARE,
    STATE_SUBSIDY,
    OPERATOR_CASH_KEPT
}
