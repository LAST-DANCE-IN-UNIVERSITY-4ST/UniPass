"use client"

import { RightOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { NotificationDto } from "../../../types/notification"
import { formatRelativeTime } from "../lib/formatNotificationTime"
import { notificationMeta, toneColors } from "../lib/notificationMeta"

export interface NotificationItemProps {
  notification: NotificationDto
  /** Called when the person opens the notification, read or unread, to see its detail (UNI-81 Q21). */
  onOpen: (notification: NotificationDto) => void
  /** Tighter row for the bell drop-down: one line of text and no category chip. */
  compact?: boolean
}

/**
 * One row of the bell list and the inbox: a round icon in the colour of the category, the title and relative time,
 * two lines of text, and the category chip. An unread row has a tinted background and an accent bar; a tap opens the
 * detail (UNI-81 Q16, Q21).
 */
export function NotificationItem({ notification, onOpen, compact = false }: NotificationItemProps) {
  const { locale, t } = useTranslation()
  const unread = notification.status === "SENT"
  const meta = notificationMeta(notification)
  const colors = toneColors(meta.tone)
  const category = t(meta.categoryKey, { fallback: meta.categoryFallback })

  return (
    <button
      type="button"
      onClick={() => onOpen(notification)}
      className={`group relative flex w-full cursor-pointer items-start gap-3 border-0 px-4 py-3.5 text-left transition-colors focus-visible:outline focus-visible:outline-2 focus-visible:-outline-offset-2 focus-visible:outline-primary sm:px-5 ${
        unread ? "bg-primary-soft hover:bg-primary-border" : "bg-surface hover:bg-surface-muted"
      }`}
      style={{ borderBottom: "1px solid var(--color-border)" }}
      aria-label={t("notifications.openAria", { fallback: "Xem chi tiết: {{title}}", title: notification.title })}
    >
      {unread ? <span aria-hidden className="absolute inset-y-0 left-0 w-[3px]" style={{ backgroundColor: "var(--color-primary)" }} /> : null}

      <span
        aria-hidden
        className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-lg"
        style={{ color: colors.fg, backgroundColor: colors.bg }}
      >
        <meta.Icon />
      </span>

      <span className="flex min-w-0 flex-1 flex-col gap-1">
        <span className="flex items-baseline justify-between gap-3">
          <span className="truncate text-sm" style={{ color: "var(--color-text)", fontWeight: unread ? 700 : 600 }}>
            {notification.title}
          </span>
          <span className="shrink-0 text-xs" style={{ color: unread ? "var(--color-primary-dark)" : "var(--color-text-muted)", fontWeight: unread ? 600 : 400 }}>
            {formatRelativeTime(notification.createdAt, locale)}
          </span>
        </span>
        <span className={`text-sm leading-snug ${compact ? "line-clamp-1" : "line-clamp-2"}`} style={{ color: "var(--color-text-muted)" }}>
          {notification.body}
        </span>
        {compact ? null : (
          <span className="mt-0.5 flex items-center gap-2">
            <span
              className="inline-flex items-center rounded-full px-2 py-0.5 text-[11px] font-semibold"
              style={{ color: colors.fg, backgroundColor: colors.bg }}
            >
              {category}
            </span>
          </span>
        )}
      </span>

      <RightOutlined aria-hidden className="mt-3 hidden shrink-0 text-xs opacity-0 transition-opacity group-hover:opacity-60 sm:inline" style={{ color: "var(--color-text-muted)" }} />
    </button>
  )
}
