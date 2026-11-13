"use client"

import { useEffect, useState } from "react"
import Link from "next/link"
import { Alert, Button, Empty, Skeleton, Tag } from "antd"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import { listStaffExceptions, type StaffAnalyticsQuery } from "../../../services/dashboardService"
import type { StaffException, StaffExceptionKind } from "../../../types/dashboard"
import { formatWhen } from "../lib/dashboardFormat"

const KIND_COLOR: Record<StaffExceptionKind, string> = { TAP_DENIED: "error", RIDE_OVERDUE: "warning", RIDE_EXIT_INFERRED: "orange", FRAUD_ALERT: "volcano" }
const KIND_FALLBACK: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "Quẹt bị từ chối",
  RIDE_OVERDUE: "Quá hạn chưa quẹt xuống",
  RIDE_EXIT_INFERRED: "Hệ thống tự đóng chuyến",
  FRAUD_ALERT: "Cảnh báo gian lận",
}

/**
 * The things staff should check, newest first: refused taps, rides open too long, rides the system closed without a tap-out and,
 * for the whole network, fraud alerts. Read only: no original record can be changed from here (UNI-89 SPECS 4.11).
 */
export function ExceptionsTab({ query, onOpenRide }: { query: StaffAnalyticsQuery; onOpenRide: (rideId: number) => void }) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const [items, setItems] = useState<StaffException[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    setItems(null)
    listStaffExceptions(JSON.parse(queryKey) as StaffAnalyticsQuery)
      .then((result) => {
        if (!cancelled) {
          setItems(result)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
      })
    return () => {
      cancelled = true
    }
  }, [queryKey, t])

  if (error) return <Alert type="error" showIcon title={error} />
  if (items == null) return <Skeleton active paragraph={{ rows: 5 }} />
  if (items.length === 0) return <Empty description={t("dashboard.stats.noExceptions", { fallback: "Không có gì cần kiểm tra trong kỳ này." })} />
  return (
    <div className="flex flex-col gap-2">
    {items.length >= 100 ? (
      <p className="m-0 text-xs text-text-muted">{t("dashboard.stats.exceptionsCap", { fallback: "Chỉ hiện 100 mục mới nhất của kỳ." })}</p>
    ) : null}
    <ul className="m-0 list-none rounded-lg border border-border bg-surface p-0">
      {items.map((item, index) => (
        <li key={`${item.kind}-${item.occurredAt}-${index}`} className="flex flex-wrap items-center justify-between gap-2 px-4 py-3" style={index === 0 ? undefined : { borderTop: "1px solid var(--color-border)" }}>
          <div className="min-w-0">
            <div className="flex flex-wrap items-center gap-2">
              <Tag color={KIND_COLOR[item.kind]} className="m-0">
                {t(`dashboard.stats.kind.${item.kind}`, { fallback: KIND_FALLBACK[item.kind] })}
              </Tag>
              <span className="text-sm text-text-muted">{formatWhen(item.occurredAt)}</span>
            </div>
            <p className="m-0 mt-1 text-sm text-text">
              {[item.routeCode, item.stopName, item.deviceSerial].filter(Boolean).join(" · ") || "—"}
              {item.detail ? <span className="text-text-muted"> — {item.detail}</span> : null}
            </p>
          </div>
          {item.rideId != null ? (
            <Button size="small" onClick={() => onOpenRide(item.rideId as number)}>
              {t("dashboard.stats.view", { fallback: "Xem" })}
            </Button>
          ) : item.kind === "FRAUD_ALERT" ? (
            <Link href="/fraud-alerts" className="text-sm font-semibold text-primary">
              {t("dashboard.stats.openAlerts", { fallback: "Mở cảnh báo" })}
            </Link>
          ) : null}
        </li>
      ))}
    </ul>
    <p className="m-0 text-xs text-text-muted">
      {t("dashboard.stats.fraudScopeNote", { fallback: "Cảnh báo gian lận chỉ hiện khi xem toàn mạng và không lọc theo phương tiện, tuyến hay ga." })}
    </p>
    </div>
  )
}
