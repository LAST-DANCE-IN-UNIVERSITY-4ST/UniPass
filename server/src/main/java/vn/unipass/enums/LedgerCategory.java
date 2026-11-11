package vn.unipass.enums;

/**
 * How the wallet statement groups its cards for the filter chips (UNI-80 Q7, PLAN G2). A way to read the statement,
 * not a ledger type: it never changes a balance.
 */
public enum LedgerCategory {
    TOPUP,
    SPEND,
    REFUND
}
