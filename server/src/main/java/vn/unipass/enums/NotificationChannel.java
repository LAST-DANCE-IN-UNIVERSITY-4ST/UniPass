package vn.unipass.enums;

/** Delivery channel of a notification. Only IN_APP and EMAIL are built; the rest are designed, not built. Source: docs/database/09-dispute-notification-report.md §4.4; UNI-81 Q5, B5. */
public enum NotificationChannel {
    IN_APP,
    EMAIL,
    PUSH,
    SMS,
    WEBHOOK
}
