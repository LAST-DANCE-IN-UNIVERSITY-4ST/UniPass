package vn.unipass.service;

import vn.unipass.dto.response.PageResponse;
import vn.unipass.dto.response.notification.NotificationResponse;
import vn.unipass.dto.response.notification.UnreadCountResponse;

/** Inbox of the logged-in account: list, unread count, mark read. Source: .vibe/UNI-81/SPECS.md Q15, Q16. */
public interface NotificationService {

    /** The caller's in-app notifications, newest first, optionally only unread. Source: UNI-81 Q15, Q16 (b). */
    PageResponse<NotificationResponse> list(int page, int size, boolean unreadOnly);

    /** How many in-app notifications the caller has not read. Source: UNI-81 Q16 (a). */
    UnreadCountResponse unreadCount();

    /** Marks one of the caller's notifications read; another person's id is not found. Source: UNI-81 Q15. */
    NotificationResponse markRead(Long notificationId);

    /** Marks every unread in-app notification of the caller read and returns how many changed. Source: UNI-81 Q15. */
    int markAllRead();
}
