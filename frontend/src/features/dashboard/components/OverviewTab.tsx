"use client"

import { Empty, Table, Tag, Tooltip as AntTooltip } from "antd"
import { useMemo, useState } from "react"
import { CartesianGrid, Cell, Legend, Line, LineChart, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import type { StaffAnalytics, StaffStopCount } from "../../../types/dashboard"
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

const WEEKDAYS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"]

// Taps by weekday and hour as a grid; the darker the cell, the busier. Hover shows Ant Design tooltip
// (native title is too slow / often invisible on dense cells).
function Heatmap({ cells }: { cells: StaffAnalytics["heatmap"] }) {
  const { t } = useTranslation()
  const [hover, setHover] = useState<{ day: string; hour: number; taps: number } | null>(null)
  const max = cells.reduce((best, cell) => Math.max(best, cell.taps), 0)
  if (max === 0) return <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
  const byKey = new Map(cells.map((cell) => [`${cell.weekday}-${cell.hour}`, cell.taps]))
  const peak = cells.reduce((best, cell) => (cell.taps > best.taps ? cell : best), cells[0])
  return (
    <div>
      <div className="overflow-x-auto">
        <div className="min-w-[560px]">
          <div className="grid gap-0.5" style={{ gridTemplateColumns: "2rem repeat(24, minmax(0, 1fr))" }}>
            <span />
            {Array.from({ length: 24 }, (_, hour) => (
              <span key={hour} className="text-center text-[10px] text-text-muted">
                {hour % 3 === 0 ? hour : ""}
              </span>
            ))}
            {WEEKDAYS.map((day, index) => (
              <div key={day} className="contents">
                <span className="pr-1 text-right text-[11px] text-text-muted">{day}</span>
                {Array.from({ length: 24 }, (_, hour) => {
                  const taps = byKey.get(`${index + 1}-${hour}`) ?? 0
                  const label = t("dashboard.stats.heatCell", {
                    day,
                    hour,
                    count: taps.toLocaleString("vi-VN"),
                    fallback: "{{day}} {{hour}}h: {{count}} lượt",
                  })
                  return (
                    <AntTooltip key={hour} title={label} mouseEnterDelay={0.05} destroyOnHidden>
                      <span
                        role="img"
                        aria-label={label}
                        onMouseEnter={() => setHover({ day, hour, taps })}
                        onMouseLeave={() => setHover(null)}
                        className="block h-5 cursor-pointer rounded-sm bg-primary"
                        style={{ opacity: taps === 0 ? 0.06 : 0.2 + (0.8 * taps) / max }}
                      />
                    </AntTooltip>
                  )
                })}
              </div>
            ))}
          </div>
        </div>
      </div>
      <p className="m-0 mt-2 text-xs text-text-muted" aria-live="polite">
        {hover
          ? t("dashboard.stats.heatHover", {
              day: hover.day,
              hour: hover.hour,
              count: hover.taps.toLocaleString("vi-VN"),
              fallback: "Đang xem: {{day}}, {{hour}}h — {{count}} lượt quẹt.",
            })
          : t("dashboard.stats.peak", {
              day: WEEKDAYS[peak.weekday - 1] ?? "?",
              hour: peak.hour,
              count: peak.taps.toLocaleString("vi-VN"),
              fallback: "Cao điểm: {{day}}, {{hour}}h với {{count}} lượt quẹt.",
            })}
      </p>
    </div>
  )
}

/** One bar per stop, the longest bar being the busiest stop. */
function StopBars({ rows }: { rows: StaffStopCount[] }) {
  const { t } = useTranslation()
  if (rows.length === 0) return <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
  const max = rows[0].taps
  return (
    <ol className="m-0 list-none space-y-2 p-0">
      {rows.map((row, index) => (
        <li key={row.stopId}>
          <div className="flex items-baseline justify-between gap-2 text-sm">
            <span className="truncate text-text">
              <span className="mr-1.5 text-xs text-text-muted">{index + 1}.</span>
              {row.stopName}
            </span>
            <span className="shrink-0 font-semibold tabular-nums text-text">{row.taps.toLocaleString("vi-VN")}</span>
          </div>
          <div className="mt-0.5 h-1.5 overflow-hidden rounded-full bg-surface-muted">
            <div className="h-full rounded-full bg-primary" style={{ width: `${Math.max(4, Math.round((row.taps * 100) / max))}%` }} />
          </div>
        </li>
      ))}
    </ol>
  )
}

/**
 * Overview tab: passenger trend, mode share, revenue trend, heat map, busiest stops and routes (UNI-89 SPECS 4.11).
 * Every figure is a number the server counted.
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

      <StatsPanel
        title={t("dashboard.stats.heatmap", { fallback: "Giờ cao điểm" })}
        hint={t("dashboard.stats.heatmapHint", { fallback: "Lượt quẹt theo thứ trong tuần và giờ, giờ Việt Nam. Dùng để bố trí nhân sự và thiết bị." })}
      >
        <Heatmap cells={data.heatmap} />
      </StatsPanel>

      <div className="grid gap-4 lg:grid-cols-2">
        <StatsPanel title={t("dashboard.stats.topIn", { fallback: "Top 10 ga lên nhiều nhất" })}>
          <StopBars rows={data.topStopsIn} />
        </StatsPanel>
        <StatsPanel title={t("dashboard.stats.topOut", { fallback: "Top 10 ga xuống nhiều nhất" })}>
          <StopBars rows={data.topStopsOut} />
        </StatsPanel>
      </div>

      <StatsPanel
        title={t("dashboard.stats.byRoute", { fallback: "Tuyến đông khách nhất" })}
        hint={t("dashboard.stats.byRouteHint", { fallback: "Số chuyến và cước ghi nhận theo tuyến" })}
      >
        <Table
          size="small"
          rowKey="routeId"
          pagination={false}
          dataSource={data.topRoutes}
          locale={{ emptyText: t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" }) }}
          columns={[
            {
              title: t("dashboard.stats.col.route", { fallback: "Tuyến" }),
              render: (_, row) => (
                <span>
                  <Tag color={row.modeCode === "METRO" ? "green" : "gold"} className="mr-1">
                    {row.modeCode}
                  </Tag>
                  {row.routeCode}
                </span>
              ),
            },
            {
              title: t("dashboard.stats.col.rides", { fallback: "Số chuyến" }),
              dataIndex: "rides",
              align: "right",
              render: (value: number) => value.toLocaleString("vi-VN"),
            },
            {
              title: t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }),
              dataIndex: "fareVnd",
              align: "right",
              render: (value: number) => formatVnd(value),
            },
          ]}
        />
      </StatsPanel>
    </div>
  )
}
