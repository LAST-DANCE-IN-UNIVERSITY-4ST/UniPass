"use client"

import type { ReactNode } from "react"
import { Button, Modal } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { NotificationDto } from "../../../types/notification"
import { formatNotificationTime, formatRelativeTime } from "../lib/formatNotificationTime"
import { notificationMeta, toneColors } from "../lib/notificationMeta"

export interface NotificationDetailModalProps {
  /** The notification to show, or null when the dialog is closed. */
  notification: NotificationDto | null
  onClose: () => void
}

function MetaRow({ label, children, last }: { label: string; children: ReactNode; last?: boolean }) {
  return (
    <div
      className="flex items-center justify-between gap-4 py-2.5 text-sm"
      style={last ? undefined : { borderBottom: "1px solid var(--color-border)" }}
    >
      <span style={{ color: "var(--color-text-muted)" }}>{label}</span>
      <span className="text-right font-medium" style={{ color: "var(--color-text)" }}>
        {children}
      </span>
    </div>
  )
}

/**
 * Full text of one notification: the category icon and chip, the title, the message in a readable block, and a short
 * table with the type and the time it arrived. Opening it marks it read (UNI-81 Q21).
 */
export function NotificationDetailModal({ notification, onClose }: NotificationDetailModalProps) {
  const { locale, t } = useTranslation()
  const meta = notification ? notificationMeta(notification) : null
  const colors = meta ? toneColors(meta.tone) : null

  return (
    <Modal
      open={notification !== null}
      onCancel={onClose}
      title={null}
      centered
      width={520}
      footer={
        <Button type="primary" onClick={onClose}>
          {t("notifications.detailClose", { fallback: "Đóng" })}
        </Button>
      }
      destroyOnHidden
    >
      {notification && meta && colors ? (
        <div className="flex flex-col gap-4 pt-2">
          <div className="flex items-start gap-3">
            <span
              aria-hidden
              className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full text-2xl"
              style={{ color: colors.fg, backgroundColor: colors.bg }}
            >
              <meta.Icon />
            </span>
            <div className="flex min-w-0 flex-col gap-1.5">
              <span
                className="inline-flex w-fit items-center rounded-full px-2.5 py-0.5 text-xs font-semibold"
                style={{ color: colors.fg, backgroundColor: colors.bg }}
              >
                {t(meta.categoryKey, { fallback: meta.categoryFallback })}
              </span>
              <h2 className="m-0 text-lg font-bold leading-snug" style={{ color: "var(--color-text)" }}>
                {notification.title}
              </h2>
              <span className="text-xs" style={{ color: "var(--color-text-muted)" }}>
                {formatRelativeTime(notification.createdAt, locale)}
              </span>
            </div>
          </div>

          <div
            className="rounded-lg px-4 py-3.5"
            style={{ backgroundColor: "var(--color-surface-muted)", border: "1px solid var(--color-border)" }}
          >
            <p className="m-0 whitespace-pre-line text-[15px] leading-relaxed" style={{ color: "var(--color-text)" }}>
              {notification.body}
            </p>
          </div>

          <div>
            <MetaRow label={t("notifications.detailKind", { fallback: "Loại thông báo" })}>
              {t(meta.categoryKey, { fallback: meta.categoryFallback })}
            </MetaRow>
            <MetaRow label={t("notifications.detailReceived", { fallback: "Nhận lúc" })} last>
              {formatNotificationTime(notification.createdAt, locale)}
            </MetaRow>
          </div>
        </div>
      ) : null}
    </Modal>
  )
}
