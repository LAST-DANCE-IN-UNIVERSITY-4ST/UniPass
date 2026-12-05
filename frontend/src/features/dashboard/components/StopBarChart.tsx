"use client"

import { useMemo } from "react"
import { Empty } from "antd"
import { Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffStopCount } from "../../../types/dashboard"

/** Tap tiers for bar colors (accepted taps at the stop in the period). */
type TapTrafficTier = "quiet" | "moderate" | "busy" | "peak"

const TIER_FILL: Record<TapTrafficTier, string> = {
  quiet: "var(--color-info)",
  moderate: "var(--color-primary)",
  busy: "var(--color-warning)",
  peak: "var(--color-danger)",
}

/** Below 50 = quiet; 50–199 moderate; 200–499 busy; 500+ peak. */
function tapTrafficTier(taps: number): TapTrafficTier {
  if (taps >= 500) return "peak"
  if (taps >= 200) return "busy"
  if (taps >= 50) return "moderate"
  return "quiet"
}

const BAR_SLOT_PX = 52
const CHART_HEIGHT_PX = 288

type ChartRow = StaffStopCount & {
  label: string
  tier: TapTrafficTier
  fill: string
}

function shortStopLabel(name: string, maxLen = 14): string {
  const trimmed = name.trim()
  if (trimmed.length <= maxLen) return trimmed
  return `${trimmed.slice(0, maxLen - 1)}…`
}

type Props = {
  rows: StaffStopCount[]
  limit?: number
  onStopClick?: (row: StaffStopCount) => void
}

/** Vertical bar chart for the busiest stops; color by tap tier, click opens stop detail. */
export function StopBarChart({ rows, limit = 10, onStopClick }: Props) {
  const { t } = useTranslation()
  const slice = rows.slice(0, limit)

  const tierLegend = useMemo(
    () =>
      (
        [
          { tier: "quiet" as const, key: "dashboard.stats.stopTapTier.quiet", fallback: "Dưới 50 lượt" },
          { tier: "moderate" as const, key: "dashboard.stats.stopTapTier.moderate", fallback: "50 – 199 lượt" },
          { tier: "busy" as const, key: "dashboard.stats.stopTapTier.busy", fallback: "200 – 499 lượt" },
          { tier: "peak" as const, key: "dashboard.stats.stopTapTier.peak", fallback: "Từ 500 lượt" },
        ] as const
      ).map((item) => ({
        tier: item.tier,
        label: t(item.key, { fallback: item.fallback }),
        fill: TIER_FILL[item.tier],
      })),
    [t],
  )

  const chartData = useMemo((): ChartRow[] => {
    return slice.map((row) => {
      const tier = tapTrafficTier(row.taps)
      return {
        ...row,
        label: shortStopLabel(row.stopName),
        tier,
        fill: TIER_FILL[tier],
      }
    })
  }, [slice])

  if (chartData.length === 0) {
    return <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
  }

  const chartMinWidth = Math.max(320, chartData.length * BAR_SLOT_PX)
  const interactive = onStopClick != null
  const ariaLabel = t("dashboard.stats.topStopsTitle", { fallback: "Top 10 ga đông nhất" })

  return (
    <div className="flex flex-col gap-3">
      <div className="h-72 w-full overflow-x-auto" role="img" aria-label={ariaLabel}>
        <div style={{ minWidth: chartMinWidth, height: CHART_HEIGHT_PX }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={chartData} margin={{ top: 8, right: 8, left: 0, bottom: 4 }}>
              <CartesianGrid strokeDasharray="3 3" vertical={false} />
              <XAxis dataKey="label" tick={{ fontSize: 11 }} interval={0} angle={chartData.length > 6 ? -32 : 0} textAnchor={chartData.length > 6 ? "end" : "middle"} height={chartData.length > 6 ? 56 : 36} />
              <YAxis tick={{ fontSize: 11 }} width={48} allowDecimals={false} />
              <Tooltip
                cursor={interactive ? { fill: "var(--color-surface-muted)" } : undefined}
                formatter={(value) => Number(value).toLocaleString("vi-VN")}
                labelFormatter={(_, payload) => {
                  const row = payload?.[0]?.payload as ChartRow | undefined
                  return row?.stopName ?? ""
                }}
              />
              <Bar
                dataKey="taps"
                name={t("dashboard.stats.seriesTaps", { fallback: "Lượt quẹt" })}
                radius={[4, 4, 0, 0]}
                cursor={interactive ? "pointer" : undefined}
                onClick={
                  interactive
                    ? (bar) => {
                        const row = bar?.payload as ChartRow | undefined
                        if (row) onStopClick(row)
                      }
                    : undefined
                }
              >
                {chartData.map((row) => (
                  <Cell key={row.stopId} fill={row.fill} />
                ))}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
      <ul className="m-0 flex list-none flex-wrap justify-center gap-x-4 gap-y-1 p-0 text-xs text-text-muted">
        {tierLegend.map((item) => (
          <li key={item.tier} className="flex items-center gap-1.5">
            <span className="inline-block size-2.5 shrink-0 rounded-sm" style={{ backgroundColor: item.fill }} aria-hidden />
            {item.label}
          </li>
        ))}
      </ul>
      {interactive ? (
        <p className="m-0 text-center text-xs text-text-muted">{t("dashboard.stats.stopTapClickHint", { fallback: "Chọn một ga để xem biểu đồ quẹt lên / xuống." })}</p>
      ) : null}
    </div>
  )
}