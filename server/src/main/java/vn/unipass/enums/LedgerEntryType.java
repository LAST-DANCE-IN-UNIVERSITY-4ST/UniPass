package vn.unipass.enums;

/** Entry types of tblLedgerEntry. Source: V09 CK_tblLedgerEntry_Type, docs/database/05-account-wallet.md §4.5. */
public enum LedgerEntryType {
    TOPUP,
    TICKET_PURCHASE,
    FARE_HOLD,
    FARE_RELEASE,
    FARE_CHARGE,
    SUPPLEMENT_CHARGE,
    REFUND,
    ADJUSTMENT,
    REVERSAL;

    /** Any entry can be reversed except a reversal itself (UNI-26 Q4 (1)). */
    public boolean isReversible() {
        return this != REVERSAL;
    }
}
