/** Channel a notification arrives on. Only IN_APP and EMAIL are built (UNI-81 Q5). Source: NotificationController. */
export type NotificationChannel = "IN_APP" | "EMAIL" | "PUSH" | "SMS" | "WEBHOOK"

/** SENT means unread for an in-app row; READ once the person opened it. Source: docs/database/09 §4.5. */
export type NotificationStatus = "PENDING" | "SENT" | "FAILED" | "READ"

export interface NotificationDto {
  notificationId: number
  channel: NotificationChannel
  title: string
  body: string
  /** JSON text with the event code and ids for a deep link, or null. */
  payload: string | null
  status: NotificationStatus
  createdAt: string
  readAt: string | null
}

export interface UnreadCountDto {
  unread: number
}

export interface NotificationPreferenceDto {
  channel: NotificationChannel
  enabled: boolean
  /** HH:mm:ss in Vietnam time, or null when no quiet hours are set. */
  quietHoursStart: string | null
  quietHoursEnd: string | null
}

export interface UpdateNotificationPreferenceBody {
  enabled: boolean
  quietHoursStart: string | null
  quietHoursEnd: string | null
}
