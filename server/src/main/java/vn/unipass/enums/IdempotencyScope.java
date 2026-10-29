package vn.unipass.enums;

/** The commands that carry an idempotency key: create an order and pay it. Source: srs-11 UP-PLT-01; UNI-29 Q2. */
public enum IdempotencyScope {
    TICKET_ORDER,
    PAYMENT
}
