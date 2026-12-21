"use client"

import { Empty, Skeleton } from "antd"
import { useMemo } from "react"
import { Cell, Legend, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffExceptionKind } from "../../../types/dashboard"
import { StatsPanel } from "./StatsPanel"

const KIND_COLOR: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "var(--color-danger)",
  RIDE_OVERDUE: "var(--color-warning)",
  RIDE_EXIT_INFERRED: "#d97706",
  FRAUD_ALERT: "#c2410c",
}

const KIND_FALLBACK: Record<StaffExceptionKind, string> = {
  TAP_DENIED: "Quẹt bị từ chối",
  RIDE_OVERDUE: "Quá hạn chưa quẹt xuống",
  RIDE_EXIT_INFERRED: "Hệ thống tự đóng chuyến",
  FRAUD_ALERT: "Cảnh báo gian lận",
}

function pieTooltipWithShare(value: number, total: number): string {
  const pct = total > 0 ? Math.round((value * 1000) / total) / 10 : 0
  return `${value.toLocaleString("vi-VN")} (${pct.toLocaleString("vi-VN")}%)`
}

type KindCount = { kind: StaffExceptionKind; count: number }

/** Share of each exception kind in the filtered period (counts from the exceptions API, not recomputed on the client). */
export function ExceptionKindCharts({ kindCounts, loading }: { kindCounts: KindCount[] | null; loading: boolean }) {
  const { t } = useTranslation()

  const chartData = useMemo(() => {
    if (kindCounts == null) return []
    return kindCounts
      .filter((row) => row.count > 0)
      .map((row) => ({
        kind: row.kind,
        name: t(`dashboard.stats.kind.${row.kind}`, { fallback: KIND_FALLBACK[row.kind] }),
        value: row.count,
      }))
  }, [kindCounts, t])

  const total = chartData.reduce((sum, row) => sum + row.value, 0)

  return (
    <StatsPanel
      title={t("dashboard.stats.exceptionsChartTitle", { fallback: "Tỷ trọng ngoại lệ theo loại" })}
      >
      {loading && kindCounts == null ? (
        <Skeleton active paragraph={{ rows: 4 }} />
      ) : chartData.length === 0 || total === 0 ? (
        <Empty description={t("dashboard.stats.noExceptions", { fallback: "Không có gì cần kiểm tra trong kỳ này." })} />
      ) : (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          <div
            className="h-56 w-full shrink-0"
            role="img"
            aria-label={t("dashboard.stats.exceptionsChartTitle", { fallback: "Tỷ trọng ngoại lệ theo loại" })}
          >
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                {/* Radii are a share of the room left above the legend, so the ring never clips or runs under it (fixed px did). */}
                <Pie data={chartData} dataKey="value" nameKey="name" innerRadius="58%" outerRadius="85%" paddingAngle={2}>
                  {chartData.map((entry) => (
                    <Cell key={entry.kind} fill={KIND_COLOR[entry.kind]} />
                  ))}
                </Pie>
                <Tooltip formatter={(value) => pieTooltipWithShare(Number(value), total)} />
                <Legend />
              </PieChart>
            </ResponsiveContainer>
          </div>

          <div className="flex min-w-0 flex-col justify-center">
            <p className="m-0 mb-2 text-xs font-semibold text-text-muted">
              {t("dashboard.stats.exceptionsChartBreakdown", { fallback: "Chi tiết" })}
            </p>
            <ul className="m-0 flex list-none flex-col gap-2 p-0">
              {chartData.map((row) => {
                const pct = total > 0 ? Math.round((row.value * 1000) / total) / 10 : 0
                return (
                  <li key={row.kind} className="flex items-center gap-2 text-sm">
                    <span className="h-2.5 w-2.5 shrink-0 rounded-full" style={{ backgroundColor: KIND_COLOR[row.kind] }} aria-hidden />
                    <span className="min-w-0 flex-1 truncate text-text">{row.name}</span>
                    <span className="shrink-0 tabular-nums text-text-muted">
                      {row.value.toLocaleString("vi-VN")} · {pct.toLocaleString("vi-VN")}%
                    </span>
                  </li>
                )
              })}
              <li className="mt-1 flex items-center gap-2 border-t border-border pt-2 text-sm font-semibold">
                <span className="flex-1">{t("dashboard.stats.revenueTrendTotal", { fallback: "Tổng" })}</span>
                <span className="tabular-nums">{total.toLocaleString("vi-VN")}</span>
              </li>
            </ul>
          </div>
        </div>
      )}
    </StatsPanel>
  )
}