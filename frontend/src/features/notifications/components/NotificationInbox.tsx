"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { useRouter } from "next/navigation"
import { Alert, Button, Pagination, Segmented, Skeleton } from "antd"
import { BellOutlined, CheckOutlined, SettingOutlined } from "@ant-design/icons"
import { FormPanel } from "../../../components/layout/FormPanel"
import { ApiError } from "../../../lib/api/apiClient"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listNotifications } from "../../../services/notificationService"
import { useAuthStore } from "../../../stores/authStore"
import { useNotificationStore } from "../../../stores/notificationStore"
import type { NotificationDto } from "../../../types/notification"
import { groupByDay, type DayBucket } from "../lib/formatNotificationTime"
import { notificationHref } from "../lib/notificationLink"
import { NotificationDetailModal } from "./NotificationDetailModal"
import { NotificationItem } from "./NotificationItem"

const PAGE_SIZE = 10

type InboxFilter = "all" | "unread"

const GROUP_LABELS: Record<DayBucket, { key: string; fallback: string }> = {
  today: { key: "notifications.groupToday", fallback: "Hôm nay" },
  yesterday: { key: "notifications.groupYesterday", fallback: "Hôm qua" },
  earlier: { key: "notifications.groupEarlier", fallback: "Trước đó" },
}

/**
 * The full inbox: a header with the unread summary and actions, the filter, notifications grouped by day, and pages of 10.
 * It reloads when the bell's unread count changes. Source: UNI-81 Q16 (b), Q21.
 */
export function NotificationInbox() {
  const { t } = useTranslation()
  const userType = useAuthStore((s) => s.user?.userType)
  const unread = useNotificationStore((s) => s.unread)
  const markRead = useNotificationStore((s) => s.markRead)
  const markAllRead = useNotificationStore((s) => s.markAllRead)
  const [filter, setFilter] = useState<InboxFilter>("all")
  const [page, setPage] = useState(0)
  const [items, setItems] = useState<NotificationDto[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [selected, setSelected] = useState<NotificationDto | null>(null)
  const router = useRouter()

  // Goes to the page where the person acts when the notification has one, else opens the detail; marks it read (UNI-81 Q21).
  const openDetail = (item: NotificationDto) => {
    if (item.status === "SENT") void markRead(item.notificationId)
    const href = notificationHref(item)
    if (href) {
      router.push(href)
      return
    }
    setSelected(item)
  }

  useEffect(() => {
    let cancelled = false
    const load = async () => {
      setLoading(true)
      setError(null)
      try {
        const result = await listNotifications({ page, size: PAGE_SIZE, unreadOnly: filter === "unread" })
        if (cancelled) return
        setItems(result.items)
        setTotal(result.totalElements)
      } catch (err) {
        if (cancelled) return
        setError(err instanceof ApiError && err.message ? err.message : t("notifications.loadError", { fallback: "Không tải được thông báo" }))
      } finally {
        if (!cancelled) setLoading(false)
      }
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [page, filter, unread, t])

  const groups = groupByDay(items)

  return (
    <>
      <FormPanel>
        <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-4 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
          <div className="flex min-w-0 flex-col gap-0.5">
            <h2 className="m-0 text-base font-bold sm:text-lg" style={{ color: "var(--color-text)" }}>
              {t("notifications.inboxTitle", { fallback: "Hộp thư thông báo" })}
            </h2>
            <span className="text-sm" style={{ color: unread > 0 ? "var(--color-primary-dark)" : "var(--color-text-muted)", fontWeight: unread > 0 ? 600 : 400 }}>
              {unread > 0
                ? t("notifications.unreadSummary", { fallback: "{{count}} thông báo chưa đọc", count: unread })
                : t("notifications.allRead", { fallback: "Bạn đã đọc hết thông báo" })}
            </span>
          </div>
          <div className="flex flex-wrap items-center gap-2">
            <Button icon={<CheckOutlined />} disabled={unread === 0} onClick={() => void markAllRead()}>
              {t("notifications.markAllRead", { fallback: "Đánh dấu tất cả đã đọc" })}
            </Button>
            {userType === "PASSENGER" ? (
              <Link href="/notifications/settings">
                <Button icon={<SettingOutlined />}>{t("notifications.settingsLink", { fallback: "Cài đặt thông báo" })}</Button>
              </Link>
            ) : null}
          </div>
        </div>

        <div className="px-4 py-3 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)", backgroundColor: "var(--color-surface-muted)" }}>
          <Segmented<InboxFilter>
            value={filter}
            onChange={(value) => {
              setFilter(value)
              setPage(0)
            }}
            options={[
              { value: "all", label: t("notifications.filterAll", { fallback: "Tất cả" }) },
              {
                value: "unread",
                label:
                  unread > 0
                    ? `${t("notifications.filterUnread", { fallback: "Chưa đọc" })} (${unread})`
                    : t("notifications.filterUnread", { fallback: "Chưa đọc" }),
              },
            ]}
          />
        </div>

        {error ? (
          <div className="p-4 sm:p-5">
            <Alert type="error" showIcon message={error} />
          </div>
        ) : loading ? (
          <div className="flex flex-col gap-1 p-4 sm:p-5">
            {Array.from({ length: 4 }, (_, index) => (
              <Skeleton key={index} active avatar paragraph={{ rows: 1 }} />
            ))}
          </div>
        ) : items.length === 0 ? (
          <div className="flex flex-col items-center gap-3 px-4 py-14 text-center">
            <span
              aria-hidden
              className="flex h-16 w-16 items-center justify-center rounded-full text-3xl"
              style={{ color: "var(--color-primary)", backgroundColor: "var(--color-primary-soft)" }}
            >
              <BellOutlined />
            </span>
            <span className="text-base font-semibold" style={{ color: "var(--color-text)" }}>
              {filter === "unread"
                ? t("notifications.emptyUnread", { fallback: "Không còn thông báo chưa đọc" })
                : t("notifications.empty", { fallback: "Chưa có thông báo nào" })}
            </span>
            <span className="max-w-sm text-sm" style={{ color: "var(--color-text-muted)" }}>
              {t("notifications.emptyHint", { fallback: "Thông báo về hồ sơ, vé, chuyến đi và ví của bạn sẽ hiện ở đây." })}
            </span>
          </div>
        ) : (
          <div className="overflow-hidden">
            {groups.map((group) => (
              <section key={group.bucket + group.items[0].notificationId}>
                <h3
                  className="m-0 px-4 py-2 text-xs font-semibold uppercase tracking-wide sm:px-5"
                  style={{ color: "var(--color-text-muted)", backgroundColor: "var(--color-surface-muted)", borderBottom: "1px solid var(--color-border)" }}
                >
                  {t(GROUP_LABELS[group.bucket].key, { fallback: GROUP_LABELS[group.bucket].fallback })}
                </h3>
                {group.items.map((item) => (
                  <NotificationItem key={item.notificationId} notification={item} onOpen={openDetail} />
                ))}
              </section>
            ))}
          </div>
        )}

        {total > PAGE_SIZE ? (
          <div className="flex justify-center px-4 py-3.5" style={{ borderTop: "1px solid var(--color-border)" }}>
            <Pagination current={page + 1} pageSize={PAGE_SIZE} total={total} showSizeChanger={false} onChange={(next) => setPage(next - 1)} />
          </div>
        ) : null}
      </FormPanel>
      <NotificationDetailModal notification={selected} onClose={() => setSelected(null)} />
    </>
  )
}
