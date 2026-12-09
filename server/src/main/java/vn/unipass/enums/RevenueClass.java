package vn.unipass.enums;

/**
 * Kind of a settlement line. P0 writes SINGLE_RIDE and PASS_PRORATA (paid by riders), and FREE_IMPUTED and RING1_SUBSIDY (paid by
 * the state, UNI-99); CASH_OFFSET stays in the check but is not written (UNI-55 Q11).
 * Source: V11 and V57 CK_tblSettlementLine_Class, docs/database/08-revenue-clearing.md §4.9.
 */
public enum RevenueClass {
    SINGLE_RIDE,
    PASS_DIRECT,
    PASS_PRORATA,
    FREE_IMPUTED,
    RING1_SUBSIDY,
    ADJUSTMENT,
    DEDUCTION,
    CASH_OFFSET
}
