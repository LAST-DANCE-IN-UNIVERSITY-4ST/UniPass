"use client"

import { useState } from "react"
import Link from "next/link"
import { CloseOutlined } from "@ant-design/icons"
import { Button } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { useNotificationStore } from "../../../stores/notificationStore"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import { notificationHref } from "../lib/notificationLink"
import { notificationCode } from "../lib/notificationMeta"
import type { NotificationDto } from "../../../types/notification"

function topUpAmountVnd(notification: NotificationDto): number | null {
  if (!notification.payload) return null
  try {
    const parsed: unknown = JSON.parse(notification.payload)
    if (typeof parsed !== "object" || parsed === null) return null
    const raw = (parsed as { topUpVnd?: unknown }).topUpVnd
    return typeof raw === "number" && Number.isSafeInteger(raw) && raw > 0 ? raw : null
  } catch {
    return null
  }
}

/**
 * Small floating notice after a scan is refused for a short wallet. One line, the suggested top-up in green, then the button.
 */
export function ShortBalanceToast() {
  const { t } = useTranslation()
  const latest = useNotificationStore((s) => s.latest)
  const markRead = useNotificationStore((s) => s.markRead)
  const [hiddenId, setHiddenId] = useState<number | null>(null)
  const notice = latest.find(
    (item) => item.status === "SENT" && notificationCode(item) === "TAP_DENIED_INSUFFICIENT_BALANCE",
  )
  if (!notice || notice.notificationId === hiddenId) return null
  const href = notificationHref(notice)
  const amount = topUpAmountVnd(notice)
  if (!href) return null

  return (
    <div className="pointer-events-none fixed inset-x-0 top-16 z-[1050] flex justify-center px-4 sm:top-[4.5rem]">
      <section
        role="status"
        aria-live="polite"
        className="pointer-events-auto w-full max-w-xs overflow-hidden rounded-2xl border border-primary-border bg-surface shadow-popover"
      >
        <div className="flex items-start gap-2 px-3.5 pt-3">
          <p className="m-0 flex-1 text-sm font-semibold leading-snug text-text">
            {t("wallet.shortBalanceToast", { fallback: "Ví không đủ số dư, cần nạp thêm" })}
          </p>
          <Button
            type="text"
            size="small"
            shape="circle"
            icon={<CloseOutlined />}
            aria-label={t("common.close", { fallback: "Đóng" })}
            onClick={() => setHiddenId(notice.notificationId)}
          />
        </div>
        {amount != null ? (
          <p className="m-0 px-3.5 py-2 text-center text-3xl font-extrabold tabular-nums text-primary">{formatVnd(amount)}</p>
        ) : null}
        <div className="px-3.5 pb-3.5">
          <Link href={href} className="block">
            <Button
              type="primary"
              block
              className="h-10 rounded-full font-semibold"
              onClick={() => {
                void markRead(notice.notificationId)
              }}
            >
              {t("wallet.topUpButton", { fallback: "Nạp tiền" })}
            </Button>
          </Link>
        </div>
      </section>
    </div>
  )
}
