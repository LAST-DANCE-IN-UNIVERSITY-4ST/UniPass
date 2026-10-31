package vn.unipass.enums;

/**
 * Kind of a settlement line. P0 writes only SINGLE_RIDE and PASS_PRORATA; CASH_OFFSET stays in the check but is not
 * written (UNI-55 Q11). Source: V11 CK_tblSettlementLine_Class, docs/database/08-revenue-clearing.md §4.9.
 */
public enum RevenueClass {
    SINGLE_RIDE,
    PASS_DIRECT,
    PASS_PRORATA,
    FREE_IMPUTED,
    ADJUSTMENT,
    DEDUCTION,
    CASH_OFFSET
}
