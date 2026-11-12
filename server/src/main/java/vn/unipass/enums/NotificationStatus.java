package vn.unipass.enums;

/** Where a notification stands. Source: docs/database/09-dispute-notification-report.md §4.5. */
public enum NotificationStatus {
    PENDING,
    SENT,
    FAILED,
    READ
}
