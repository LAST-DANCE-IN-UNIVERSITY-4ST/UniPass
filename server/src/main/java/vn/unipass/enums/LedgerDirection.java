package vn.unipass.enums;

/** CR adds to the wallet, DR takes from it. Source: docs/database/05-account-wallet.md §4.5. */
public enum LedgerDirection {
    CR(1),
    DR(-1);

    private final int sign;

    LedgerDirection(int sign) {
        this.sign = sign;
    }

    public int sign() {
        return sign;
    }

    /** The direction of a reversal line (UNI-26 spec 1.4a). */
    public LedgerDirection opposite() {
        return this == CR ? DR : CR;
    }
}
