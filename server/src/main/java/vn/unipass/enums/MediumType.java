package vn.unipass.enums;

/** Ways to pass a gate. Source: V07 CK_tblFareMedium_Type, docs/database/05-account-wallet.md §4.3. */
public enum MediumType {
    APP_QR,
    NFC_CARD,
    CCCD_CHIP,
    BANK_CARD_EMV,
    PAPER_QR_TICKET,
    STAMP_QR;

    /** True for the two cards of which one account may have a single ACTIVE one (UP-WAL-02). */
    public boolean isCard() {
        return this == APP_QR || this == NFC_CARD;
    }
}
