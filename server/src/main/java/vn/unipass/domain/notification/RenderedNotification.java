package vn.unipass.domain.notification;

/** Title and body after the placeholders were filled. Source: docs/database/09-dispute-notification-report.md §4.5. */
public record RenderedNotification(String title, String body) {
}
