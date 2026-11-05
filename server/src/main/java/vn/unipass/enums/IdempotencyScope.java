package vn.unipass.enums;

/** The commands that carry an idempotency key: create an order, pay it, and top up a wallet. Source: srs-11 UP-PLT-01; UNI-29 Q2; UNI-72 Q8. */
public enum IdempotencyScope {
    TICKET_ORDER,
    PAYMENT,
    WALLET_TOPUP
}
