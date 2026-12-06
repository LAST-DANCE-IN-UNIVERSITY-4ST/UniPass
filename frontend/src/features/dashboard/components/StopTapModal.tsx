"use client"

import { useEffect, useMemo, useState } from "react"
import { Alert, Empty, Select, Skeleton } from "antd"
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { ApiError } from "../../../lib/api/apiClient"
import {
  getStopTapFilterOptions,
  getStopTapTrend,
  type StaffAnalyticsQuery,
  type StaffStopTapModalParams,
} from "../../../services/dashboardService"
import type { StaffStopCount, StaffStopTapTrend } from "../../../types/dashboard"
import { DashboardModal } from "../lib/dashboardOverlayModal"

type Props = {
  open: boolean
  stop: StaffStopCount | null
  query: StaffAnalyticsQuery
  onClose: () => void
}

function formatBusinessDate(isoDate: string): string {
  const [y, m, d] = isoDate.split("-").map(Number)
  if (!y || !m || !d) return isoDate
  return new Date(Date.UTC(y, m - 1, d)).toLocaleDateString("vi-VN", { day: "2-digit", month: "2-digit", year: "numeric", timeZone: "UTC" })
}

/** Modal chart: tap-in / tap-out at one stop with server-side filters. */
export function StopTapModal({ open, stop, query, onClose }: Props) {
  const { t } = useTranslation()
  const queryKey = JSON.stringify(query)
  const parsedQuery = useMemo(() => JSON.parse(queryKey) as StaffAnalyticsQuery, [queryKey])

  const [modalFilter, setModalFilter] = useState<StaffStopTapModalParams>({})
  const [businessDateOptions, setBusinessDateOptions] = useState<string[]>([])
  const [trend, setTrend] = useState<StaffStopTapTrend | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const modalFilterKey = JSON.stringify(modalFilter)
  const stopId = stop?.stopId

  useEffect(() => {
    if (!open || stopId == null) return
    setModalFilter({})
    setTrend(null)
    setError(null)
    let cancelled = false
    getStopTapFilterOptions(parsedQuery, stopId)
      .then((options) => {
        if (!cancelled) setBusinessDateOptions(options.businessDates ?? [])
      })
      .catch((err) => {
        if (!cancelled) {
          setBusinessDateOptions([])
          setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.filterOptionsError", { fallback: "Không tải được giá trị lọc cột từ máy chủ." }))
        }
      })
    return () => {
      cancelled = true
    }
  }, [open, parsedQuery, queryKey, stopId, t])

  useEffect(() => {
    if (!open || stopId == null) return
    let cancelled = false
    setLoading(true)
    getStopTapTrend(parsedQuery, stopId, JSON.parse(modalFilterKey) as StaffStopTapModalParams)
      .then((data) => {
        if (!cancelled) {
          setTrend(data)
          setError(null)
        }
      })
      .catch((err) => {
        if (!cancelled) {
          setTrend(null)
          setError(err instanceof ApiError && err.message ? err.message : t("dashboard.stats.loadError", { fallback: "Không tải được dữ liệu. Hãy thử lại." }))
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [modalFilterKey, open, parsedQuery, queryKey, stopId, t])

  const chartRows =
    trend?.trend.map((point) => ({
      ...point,
      label:
        trend.granularity === "HOUR"
          ? `${point.bucket.slice(11)}h`
          : `${point.bucket.slice(8, 10)}/${point.bucket.slice(5, 7)}`,
    })) ?? []

  const title =
    stop != null
      ? t("dashboard.stats.stopTapModalTitle", { stop: stop.stopName, fallback: "Quẹt tại {{stop}}" })
      : t("dashboard.stats.stop", { fallback: "Ga / điểm dừng" })

  return (
    <DashboardModal open={open} title={title} onCancel={onClose} footer={null} width={720}>
      <div className="mb-4 flex flex-col gap-3 sm:flex-row sm:flex-wrap">
        <div className="min-w-[12rem] flex-1">
          <p className="m-0 mb-1 text-xs text-text-muted">{t("dashboard.stats.col.type", { fallback: "Loại" })}</p>
          <Select
            mode="multiple"
            allowClear
            className="w-full"
            placeholder={t("dashboard.stats.stopTapTypeAll", { fallback: "Tap-in và tap-out" })}
            value={modalFilter.tapTypes}
            onChange={(values) => setModalFilter((prev) => ({ ...prev, tapTypes: values.length ? values : undefined }))}
            options={[
              { value: "IN", label: t("dashboard.stats.tapIn", { fallback: "Quẹt lên" }) },
              { value: "OUT", label: t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" }) },
            ]}
          />
        </div>
        <div className="min-w-[12rem] flex-1">
          <p className="m-0 mb-1 text-xs text-text-muted">{t("dashboard.stats.col.time", { fallback: "Thời gian" })}</p>
          <Select
            mode="multiple"
            allowClear
            showSearch
            className="w-full"
            placeholder={t("dashboard.stats.stopTapDateAll", { fallback: "Mọi ngày trong kỳ" })}
            value={modalFilter.businessDates}
            onChange={(values) => setModalFilter((prev) => ({ ...prev, businessDates: values.length ? values : undefined }))}
            options={businessDateOptions.map((day) => ({ value: day, label: formatBusinessDate(day) }))}
          />
        </div>
      </div>

      {trend != null ? (
        <p className="m-0 mb-2 text-sm text-text-muted">
          {t("dashboard.stats.stopTapTotals", {
            tapIn: trend.tapInTotal.toLocaleString("vi-VN"),
            tapOut: trend.tapOutTotal.toLocaleString("vi-VN"),
            fallback: "Tổng: {{tapIn}} quẹt lên · {{tapOut}} quẹt xuống",
          })}
        </p>
      ) : null}

      {error ? <Alert className="mb-3" type="error" showIcon title={error} /> : null}

      {loading && trend == null ? (
        <Skeleton active paragraph={{ rows: 6 }} />
      ) : chartRows.length === 0 ? (
        <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
      ) : (
        <div className="h-64 w-full" role="img" aria-label={title}>
          <ResponsiveContainer width="100%" height="100%">
            <LineChart data={chartRows}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} />
              <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
              <YAxis tick={{ fontSize: 11 }} width={48} allowDecimals={false} />
              <Tooltip />
              <Legend />
              <Line
                type="monotone"
                dataKey="tapIn"
                name={t("dashboard.stats.tapIn", { fallback: "Quẹt lên" })}
                stroke="var(--color-primary)"
                strokeWidth={2}
                dot={false}
              />
              <Line
                type="monotone"
                dataKey="tapOut"
                name={t("dashboard.stats.tapOut", { fallback: "Quẹt xuống" })}
                stroke="var(--color-metro)"
                strokeWidth={2}
                dot={false}
              />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </DashboardModal>
  )
}