package vn.unipass.enums;

/**
 * The commands that carry an idempotency key: create an order, pay it, top up a wallet, and refund a cancelled ticket.
 * Named {@code REFUND}, not {@code TICKET_CANCEL}, to stay at or under the 12-character length of {@code TICKET_ORDER} /
 * {@code WALLET_TOPUP} — a longer name would shrink {@link vn.unipass.service.calculator.IdempotencyKeys#CLIENT_KEY_MAX}
 * for every scope and break existing boundary tests (UNI-75 Q1).
 * Source: srs-11 UP-PLT-01; UNI-29 Q2; UNI-72 Q8; UNI-75 Q1.
 */
public enum IdempotencyScope {
    TICKET_ORDER,
    PAYMENT,
    WALLET_TOPUP,
    REFUND
}
