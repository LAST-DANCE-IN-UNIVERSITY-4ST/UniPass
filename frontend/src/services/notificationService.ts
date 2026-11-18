import { apiRequest } from "../lib/api/apiClient"
import type {
  NotificationDto,
  NotificationPreferenceDto,
  UnreadCountDto,
  UpdateNotificationPreferenceBody,
} from "../types/notification"
import type { PageResponse } from "../types/page"

export interface NotificationQuery {
  page?: number
  size?: number
  unreadOnly?: boolean
}

/** The caller's in-app notifications, newest first. Source: NotificationController GET /notifications (UNI-81 Q15). */
export function listNotifications(query: NotificationQuery = {}): Promise<PageResponse<NotificationDto>> {
  const params = new URLSearchParams()
  params.set("page", String(query.page ?? 0))
  params.set("size", String(query.size ?? 20))
  if (query.unreadOnly) params.set("unreadOnly", "true")
  return apiRequest<PageResponse<NotificationDto>>(`/notifications?${params.toString()}`)
}

/** Unread count for the bell. Source: NotificationController GET /notifications/unread-count. */
export function getUnreadCount(): Promise<UnreadCountDto> {
  return apiRequest<UnreadCountDto>("/notifications/unread-count")
}

/** Marks one of the caller's notifications read. Source: NotificationController POST /notifications/{id}/read. */
export function markNotificationRead(notificationId: number): Promise<NotificationDto> {
  return apiRequest<NotificationDto>(`/notifications/${notificationId}/read`, { method: "POST" })
}

/** Marks all unread notifications read and returns how many changed. Source: NotificationController POST /notifications/read-all. */
export function markAllNotificationsRead(): Promise<number> {
  return apiRequest<number>("/notifications/read-all", { method: "POST" })
}

/** The passenger's channel settings (EMAIL). Source: NotificationPreferenceController GET /notifications/preferences (UNI-81 Q10). */
export function getNotificationPreferences(): Promise<NotificationPreferenceDto[]> {
  return apiRequest<NotificationPreferenceDto[]>("/notifications/preferences")
}

/** Saves the EMAIL switch and quiet hours. Source: NotificationPreferenceController PATCH /notifications/preferences/EMAIL. */
export function updateEmailPreference(body: UpdateNotificationPreferenceBody): Promise<NotificationPreferenceDto> {
  return apiRequest<NotificationPreferenceDto>("/notifications/preferences/EMAIL", { method: "PATCH", body })
}
