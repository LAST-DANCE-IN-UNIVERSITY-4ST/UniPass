"use client"

import { Empty } from "antd"
import { useMemo } from "react"
import { CartesianGrid, Cell, Legend, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffAnalytics } from "../../../types/dashboard"
import { formatVnd } from "../../gate/lib/formatVnd"
import { StatsPanel } from "./StatsPanel"

const MODE_COLORS: Record<string, string> = {
  BUS: "var(--color-bus)",
  METRO: "var(--color-metro)",
  BRT: "var(--color-bus)",
}

function bucketLabel(bucket: string, granularity: StaffAnalytics["granularity"]): string {
  return granularity === "HOUR" ? `${bucket.slice(11)}h` : `${bucket.slice(8, 10)}/${bucket.slice(5, 7)}`
}

function pieTooltipWithShare(value: number, total: number, formatAmount: (amount: number) => string): string {
  const pct = total > 0 ? Math.round((value * 1000) / total) / 10 : 0
  return `${formatAmount(value)} (${pct.toLocaleString("vi-VN")}%)`
}

/**
 * Overview charts: passenger trend, mode share, and recorded revenue trend.
 */
export function OverviewTab({ data }: { data: StaffAnalytics }) {
  const { t } = useTranslation()
  const trend = data.trend.map((point) => ({
    ...point,
    passengers: point.tapIn,
    label: bucketLabel(point.bucket, data.granularity),
  }))
  const modeShare = data.byMode.map((row) => ({
    name: row.modeName,
    code: row.modeCode,
    value: row.rides,
  }))
  const modeFareShare = data.byMode.map((row) => ({
    name: row.modeName,
    code: row.modeCode,
    value: row.fareVnd,
  }))
  const totalRides = modeShare.reduce((sum, row) => sum + row.value, 0)
  const totalFare = modeFareShare.reduce((sum, row) => sum + row.value, 0)

  const modeDetails = useMemo(() => {
    return data.byMode.map((row) => {
      const ridePct = totalRides > 0 ? Math.round((row.rides * 1000) / totalRides) / 10 : 0
      const farePct = totalFare > 0 ? Math.round((row.fareVnd * 1000) / totalFare) / 10 : 0
      const avgFare = row.rides > 0 ? Math.round(row.fareVnd / row.rides) : null
      return { ...row, ridePct, farePct, avgFare }
    })
  }, [data.byMode, totalFare, totalRides])

  const { fareChartRows, fareModes } = useMemo(() => {
    const rows = data.fareTrend ?? []
    const modeNames = new Map<string, string>()
    for (const row of data.byMode) {
      modeNames.set(row.modeCode, row.modeName)
    }
    for (const row of rows) {
      modeNames.set(row.modeCode, row.modeName)
    }
    const buckets = [...new Set(rows.map((r) => r.bucket))].sort()
    const chartRows = buckets.map((bucket) => {
      const point: Record<string, string | number> = { bucket, label: bucketLabel(bucket, data.granularity) }
      let total = 0
      for (const row of rows.filter((r) => r.bucket === bucket)) {
        point[row.modeCode] = row.fareVnd
        total += row.fareVnd
      }
      point.total = total
      return point
    })
    const modes = [...modeNames.entries()]
      .filter(([code]) => rows.some((r) => r.modeCode === code))
      .map(([code, name]) => ({ code, name }))
    return { fareChartRows: chartRows, fareModes: modes }
  }, [data.fareTrend, data.byMode, data.granularity])

  return (
    <div className="flex flex-col gap-4">
      <StatsPanel
        title={t("dashboard.stats.trendPassengers", { fallback: "Lượt khách theo thời gian" })}
        hint={
          data.granularity === "HOUR"
            ? t("dashboard.stats.trendHour", { fallback: "Theo giờ trong ngày, lượt quẹt lên được chấp nhận" })
            : t("dashboard.stats.trendDay", { fallback: "Theo ngày, lượt quẹt lên được chấp nhận" })
        }
      >
        {trend.length === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="h-64 w-full" role="img" aria-label={t("dashboard.stats.trendPassengers", { fallback: "Lượt khách theo thời gian" })}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={trend}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
                <YAxis tick={{ fontSize: 11 }} width={48} allowDecimals={false} />
                <Tooltip />
                <Legend />
                <Line
                  type="monotone"
                  dataKey="passengers"
                  name={t("dashboard.stats.kpi.passengers", { fallback: "Lượt khách (quẹt lên)" })}
                  stroke="var(--color-primary)"
                  strokeWidth={2}
                  dot={false}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </StatsPanel>

      <StatsPanel title={t("dashboard.stats.modeShareTitle", { fallback: "Tỷ trọng lượt khách theo phương tiện" })} hint={t("dashboard.stats.byModeHint", { fallback: "Số chuyến và cước ghi nhận theo phương tiện" })}>
        {modeShare.length === 0 || totalRides === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="flex flex-col gap-4">
            <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
              <div className="flex min-w-0 flex-col">
                <p className="m-0 mb-2 text-center text-xs font-semibold text-text-muted sm:text-left">
                  {t("dashboard.stats.modeShareRidesChart", { fallback: "Tỷ trọng chuyến hoàn tất" })}
                </p>
                <div
                  className="h-52 w-full sm:h-56"
                  role="img"
                  aria-label={t("dashboard.stats.modeShareRidesChart", { fallback: "Tỷ trọng chuyến hoàn tất" })}
                >
                  <ResponsiveContainer width="100%" height="100%">
                    <PieChart>
                      <Pie data={modeShare} dataKey="value" nameKey="name" innerRadius={48} outerRadius={76} paddingAngle={2}>
                        {modeShare.map((entry) => (
                          <Cell key={entry.code} fill={MODE_COLORS[entry.code] ?? "var(--color-primary)"} />
                        ))}
                      </Pie>
                      <Tooltip
                        formatter={(value) =>
                          pieTooltipWithShare(Number(value), totalRides, (amount) => amount.toLocaleString("vi-VN"))
                        }
                      />
                      <Legend />
                    </PieChart>
                  </ResponsiveContainer>
                </div>
              </div>

              <div className="flex min-w-0 flex-col">
                <p className="m-0 mb-2 text-center text-xs font-semibold text-text-muted sm:text-left">
                  {t("dashboard.stats.modeShareFareChart", { fallback: "Tỷ trọng doanh thu ghi nhận" })}
                </p>
                {totalFare === 0 ? (
                  <Empty className="my-6" description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
                ) : (
                  <div
                    className="h-52 w-full sm:h-56"
                    role="img"
                    aria-label={t("dashboard.stats.modeShareFareChart", { fallback: "Tỷ trọng doanh thu ghi nhận" })}
                  >
                    <ResponsiveContainer width="100%" height="100%">
                      <PieChart>
                        <Pie data={modeFareShare} dataKey="value" nameKey="name" innerRadius={48} outerRadius={76} paddingAngle={2}>
                          {modeFareShare.map((entry) => (
                            <Cell key={entry.code} fill={MODE_COLORS[entry.code] ?? "var(--color-primary)"} />
                          ))}
                        </Pie>
                        <Tooltip
                          formatter={(value) => pieTooltipWithShare(Number(value), totalFare, formatVnd)}
                        />
                        <Legend />
                      </PieChart>
                    </ResponsiveContainer>
                  </div>
                )}
              </div>
            </div>

            <section aria-labelledby="mode-share-detail-heading">
              <h4 id="mode-share-detail-heading" className="m-0 mb-2 text-xs font-semibold text-text-muted">
                {t("dashboard.stats.modeShareDetailTitle", { fallback: "Chi tiết theo phương tiện" })}
              </h4>
              <div className="overflow-x-auto rounded-md border border-border">
                <table className="w-full min-w-[36rem] border-collapse text-sm">
                  <thead>
                    <tr className="border-b border-border bg-surface-muted text-left text-xs text-text-muted">
                      <th className="px-3 py-2 font-semibold">{t("dashboard.stats.col.mode", { fallback: "Phương tiện" })}</th>
                      <th className="px-3 py-2 font-semibold text-right">{t("dashboard.stats.col.rides", { fallback: "Chuyến đã xong" })}</th>
                      <th className="px-3 py-2 font-semibold text-right">{t("dashboard.stats.modeShareColRideShare", { fallback: "Tỷ trọng chuyến" })}</th>
                      <th className="px-3 py-2 font-semibold text-right">{t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" })}</th>
                      <th className="px-3 py-2 font-semibold text-right">{t("dashboard.stats.modeShareColFareShare", { fallback: "Tỷ trọng doanh thu" })}</th>
                      <th className="px-3 py-2 font-semibold text-right">{t("dashboard.stats.modeShareAvgFare", { fallback: "Cước bình quân / chuyến" })}</th>
                    </tr>
                  </thead>
                  <tbody>
                    {modeDetails.map((row) => (
                      <tr key={row.modeCode} className="border-b border-border last:border-b-0">
                        <td className="px-3 py-2">
                          <span className="inline-flex items-center gap-2">
                            <span
                              className="h-2.5 w-2.5 shrink-0 rounded-full"
                              style={{ backgroundColor: MODE_COLORS[row.modeCode] ?? "var(--color-primary)" }}
                              aria-hidden
                            />
                            {row.modeName}
                          </span>
                        </td>
                        <td className="px-3 py-2 text-right tabular-nums">{row.rides.toLocaleString("vi-VN")}</td>
                        <td className="px-3 py-2 text-right tabular-nums text-text-muted">{row.ridePct.toLocaleString("vi-VN")}%</td>
                        <td className="px-3 py-2 text-right tabular-nums font-medium">{formatVnd(row.fareVnd)}</td>
                        <td className="px-3 py-2 text-right tabular-nums text-text-muted">{row.farePct.toLocaleString("vi-VN")}%</td>
                        <td className="px-3 py-2 text-right tabular-nums text-text-muted">{row.avgFare == null ? "—" : formatVnd(row.avgFare)}</td>
                      </tr>
                    ))}
                    <tr className="bg-surface-muted font-semibold">
                      <td className="px-3 py-2">{t("dashboard.stats.revenueTrendTotal", { fallback: "Tổng" })}</td>
                      <td className="px-3 py-2 text-right tabular-nums">{totalRides.toLocaleString("vi-VN")}</td>
                      <td className="px-3 py-2 text-right tabular-nums">100%</td>
                      <td className="px-3 py-2 text-right tabular-nums">{formatVnd(totalFare)}</td>
                      <td className="px-3 py-2 text-right tabular-nums">100%</td>
                      <td className="px-3 py-2 text-right tabular-nums text-text-muted">
                        {totalRides > 0 ? formatVnd(Math.round(totalFare / totalRides)) : "—"}
                      </td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </section>
          </div>
        )}
      </StatsPanel>

      <StatsPanel
        title={t("dashboard.stats.revenueTrendTitle", { fallback: "Doanh thu ghi nhận theo thời gian" })}
        hint={t("dashboard.stats.revenueTrendHint", { fallback: "Cước chuyến hoàn tất hoặc suy ra kết thúc, theo bộ lọc ngày phía trên" })}
      >
        {fareChartRows.length === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="h-64 w-full" role="img" aria-label={t("dashboard.stats.revenueTrendTitle", { fallback: "Doanh thu ghi nhận theo thời gian" })}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={fareChartRows}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
                <YAxis tick={{ fontSize: 11 }} width={72} tickFormatter={(value: number) => formatVnd(value)} />
                <Tooltip formatter={(value) => formatVnd(Number(value))} />
                <Legend />
                {fareModes.map((mode) => (
                  <Line
                    key={mode.code}
                    type="monotone"
                    dataKey={mode.code}
                    name={mode.name}
                    stroke={MODE_COLORS[mode.code] ?? "var(--color-primary)"}
                    strokeWidth={2}
                    dot={false}
                    connectNulls
                  />
                ))}
                <Line
                  type="monotone"
                  dataKey="total"
                  name={t("dashboard.stats.revenueTrendTotal", { fallback: "Tổng" })}
                  stroke="var(--color-text)"
                  strokeWidth={2}
                  strokeDasharray="4 4"
                  dot={false}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </StatsPanel>
    </div>
  )
}
