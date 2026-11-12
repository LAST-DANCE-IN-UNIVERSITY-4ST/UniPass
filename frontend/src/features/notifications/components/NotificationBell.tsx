"use client"

import { useState } from "react"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { Badge, Button, Empty, Popover, Skeleton, Tooltip } from "antd"
import { BellOutlined } from "@ant-design/icons"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useAuthStore } from "../../../stores/authStore"
import { useNotificationStore } from "../../../stores/notificationStore"
import { useNotificationStream } from "../hooks/useNotificationStream"
import { notificationHref } from "../lib/notificationLink"
import type { NotificationDto } from "../../../types/notification"
import { NotificationDetailModal } from "./NotificationDetailModal"
import { NotificationItem } from "./NotificationItem"

/**
 * The bell in the header: unread count and a drop-down with the 10 newest notifications, for passengers and staff alike.
 * It opens the live stream once the session is authenticated. Source: UNI-81 Q16 (a), B13.
 */
export function NotificationBell() {
  const { t } = useTranslation()
  const status = useAuthStore((s) => s.status)
  const unread = useNotificationStore((s) => s.unread)
  const latest = useNotificationStore((s) => s.latest)
  const loading = useNotificationStore((s) => s.loading)
  const failed = useNotificationStore((s) => s.failed)
  const markRead = useNotificationStore((s) => s.markRead)
  const markAllRead = useNotificationStore((s) => s.markAllRead)
  const router = useRouter()
  const [open, setOpen] = useState(false)
  const [selected, setSelected] = useState<NotificationDto | null>(null)

  // Goes to the page where the person acts when the notification has one, else opens the detail; marks it read (UNI-81 Q21).
  const openDetail = (item: NotificationDto) => {
    setOpen(false)
    if (item.status === "SENT") void markRead(item.notificationId)
    const href = notificationHref(item)
    if (href) {
      router.push(href)
      return
    }
    setSelected(item)
  }

  useNotificationStream(status === "authenticated")

  const label = t("layout.notifications", { fallback: "Thông báo" })
  const panel = (
    <div className="flex w-[min(92vw,380px)] flex-col">
      <div className="flex items-center justify-between gap-2 px-4 py-3" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <span className="flex items-center gap-2 text-sm font-bold" style={{ color: "var(--color-text)" }}>
          {label}
          {unread > 0 ? (
            <span
              className="inline-flex min-w-5 items-center justify-center rounded-full px-1.5 text-[11px] font-semibold"
              style={{ color: "var(--color-text-inverse)", backgroundColor: "var(--color-primary)" }}
            >
              {unread > 99 ? "99+" : unread}
            </span>
          ) : null}
        </span>
        <Button type="link" size="small" disabled={unread === 0} onClick={() => void markAllRead()}>
          {t("notifications.markAllRead", { fallback: "Đánh dấu tất cả đã đọc" })}
        </Button>
      </div>
      <div className="max-h-[60dvh] overflow-y-auto">
        {loading && latest.length === 0 ? (
          <div className="p-4">
            <Skeleton active paragraph={{ rows: 3 }} />
          </div>
        ) : failed && latest.length === 0 ? (
          <div className="p-4 text-sm" style={{ color: "var(--color-text-muted)" }}>
            {t("notifications.loadError", { fallback: "Không tải được thông báo" })}
          </div>
        ) : latest.length === 0 ? (
          <Empty className="py-6" image={Empty.PRESENTED_IMAGE_SIMPLE} description={t("notifications.empty", { fallback: "Chưa có thông báo nào" })} />
        ) : (
          latest.map((item) => <NotificationItem key={item.notificationId} notification={item} onOpen={openDetail} compact />)
        )}
      </div>
      <div className="px-4 py-2.5 text-center" style={{ borderTop: "1px solid var(--color-border)", backgroundColor: "var(--color-surface-muted)" }}>
        <Link href="/notifications" onClick={() => setOpen(false)} className="text-sm font-semibold">
          {t("notifications.viewAll", { fallback: "Xem tất cả thông báo" })}
        </Link>
      </div>
    </div>
  )

  return (
    <>
    <Popover content={panel} trigger="click" placement="bottomRight" open={open} onOpenChange={setOpen} arrow={false} styles={{ content: { padding: 0 } }}>
      <Tooltip title={label}>
        <Badge count={unread} overflowCount={99} size="small" offset={[-4, 4]}>
          <Button
            shape="circle"
            type="text"
            className="!bg-surface/15 hover:!bg-surface/25 !text-text-inverse flex items-center justify-center w-9 h-9 sm:w-10 sm:h-10 border-0 cursor-pointer"
            icon={<BellOutlined className="!text-text-inverse text-base" aria-hidden />}
            aria-label={unread > 0 ? t("notifications.bellAria", { fallback: "Thông báo, {{count}} chưa đọc", count: unread }) : label}
          />
        </Badge>
      </Tooltip>
    </Popover>
    <NotificationDetailModal notification={selected} onClose={() => setSelected(null)} />
    </>
  )
}
