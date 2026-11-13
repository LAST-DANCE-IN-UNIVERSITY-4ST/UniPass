"use client"

import { Empty, Table, Tag } from "antd"
import { CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../gate/lib/formatVnd"
import type { StaffAnalytics, StaffStopCount } from "../../../types/dashboard"

function Panel({ title, hint, children }: { title: string; hint?: string; children: React.ReactNode }) {
  return (
    <section className="rounded-lg border border-border bg-surface">
      <header className="px-4 py-3" style={{ borderBottom: "1px solid var(--color-border)" }}>
        <h3 className="m-0 text-sm font-bold text-text">{title}</h3>
        {hint ? <p className="m-0 mt-0.5 text-xs text-text-muted">{hint}</p> : null}
      </header>
      <div className="p-3 sm:p-4">{children}</div>
    </section>
  )
}

const WEEKDAYS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"]

// Taps by weekday and hour as a grid; the darker the cell, the busier. The busiest cell is marked in the grid and named below it.
function Heatmap({ cells }: { cells: StaffAnalytics["heatmap"] }) {
  const { t } = useTranslation()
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
                  return (
                    <span
                      key={hour}
                      title={t("dashboard.stats.heatCell", { day, hour, count: taps, fallback: "{{day}} {{hour}}h: {{count}} lượt" })}
                      className="h-5 rounded-sm bg-primary"
                      style={{ opacity: taps === 0 ? 0.06 : 0.2 + (0.8 * taps) / max }}
                    />
                  )
                })}
              </div>
            ))}
          </div>
        </div>
      </div>
      <p className="m-0 mt-2 text-xs text-text-muted">
        {t("dashboard.stats.peak", {
          day: WEEKDAYS[peak.weekday - 1],
          hour: peak.hour,
          count: peak.taps.toLocaleString("vi-VN"),
          fallback: "Cao điểm: {{day}}, {{hour}}h với {{count}} lượt quẹt.",
        })}
      </p>
    </div>
  )
}

// One bar per stop, the longest bar being the busiest stop.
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
 * The overview tab: traffic trend, weekday-by-hour heat map, the busiest stops, mode and route split, and the most used
 * origin-destination pairs (UNI-89 SPECS 4.11). Every figure is a number the server counted.
 */
export function OverviewTab({ data }: { data: StaffAnalytics }) {
  const { t } = useTranslation()
  const trend = data.trend.map((point) => ({
    ...point,
    label: data.granularity === "HOUR" ? `${point.bucket.slice(11)}h` : `${point.bucket.slice(8, 10)}/${point.bucket.slice(5, 7)}`,
  }))
  return (
    <div className="flex flex-col gap-4">
      <Panel
        title={t("dashboard.stats.trend", { fallback: "Lưu lượng quẹt" })}
        hint={
          data.granularity === "HOUR"
            ? t("dashboard.stats.trendHour", { fallback: "Theo giờ trong ngày, lượt lên và lượt xuống được chấp nhận" })
            : t("dashboard.stats.trendDay", { fallback: "Theo ngày, lượt lên và lượt xuống được chấp nhận" })
        }
      >
        {trend.length === 0 ? (
          <Empty description={t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" })} />
        ) : (
          <div className="h-64 w-full" role="img" aria-label={t("dashboard.stats.trend", { fallback: "Lưu lượng quẹt" })}>
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={trend}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
                <YAxis tick={{ fontSize: 11 }} width={48} allowDecimals={false} />
                <Tooltip />
                <Legend />
                <Line type="monotone" dataKey="tapIn" name={t("dashboard.stats.kpi.tapIn", { fallback: "Lượt quẹt lên" })} stroke="var(--color-primary)" strokeWidth={2} dot={false} />
                <Line type="monotone" dataKey="tapOut" name={t("dashboard.stats.kpi.tapOut", { fallback: "Lượt quẹt xuống" })} stroke="var(--color-info)" strokeWidth={2} dot={false} />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </Panel>

      <Panel
        title={t("dashboard.stats.heatmap", { fallback: "Giờ cao điểm" })}
        hint={t("dashboard.stats.heatmapHint", { fallback: "Lượt quẹt theo thứ trong tuần và giờ, giờ Việt Nam. Dùng để bố trí nhân sự và thiết bị." })}
      >
        <Heatmap cells={data.heatmap} />
      </Panel>

      <div className="grid gap-4 lg:grid-cols-2">
        <Panel title={t("dashboard.stats.topIn", { fallback: "Top 10 ga lên nhiều nhất" })}>
          <StopBars rows={data.topStopsIn} />
        </Panel>
        <Panel title={t("dashboard.stats.topOut", { fallback: "Top 10 ga xuống nhiều nhất" })}>
          <StopBars rows={data.topStopsOut} />
        </Panel>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        {data.scopeCode === "ALL" ? (
          <Panel title={t("dashboard.stats.byMode", { fallback: "Bus và Metro" })} hint={t("dashboard.stats.byModeHint", { fallback: "Số chuyến và cước ghi nhận theo phương tiện" })}>
            <Table
              size="small"
              rowKey="modeCode"
              pagination={false}
              dataSource={data.byMode}
              locale={{ emptyText: t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" }) }}
              columns={[
                { title: t("dashboard.stats.col.mode", { fallback: "Phương tiện" }), dataIndex: "modeName" },
                { title: t("dashboard.stats.col.rides", { fallback: "Số chuyến" }), dataIndex: "rides", align: "right", render: (value: number) => value.toLocaleString("vi-VN") },
                { title: t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }), dataIndex: "fareVnd", align: "right", render: (value: number) => formatVnd(value) },
              ]}
            />
          </Panel>
        ) : null}
        <Panel title={t("dashboard.stats.byRoute", { fallback: "Tuyến đông khách nhất" })} hint={t("dashboard.stats.byRouteHint", { fallback: "Số chuyến và cước ghi nhận theo tuyến" })}>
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
              { title: t("dashboard.stats.col.rides", { fallback: "Số chuyến" }), dataIndex: "rides", align: "right", render: (value: number) => value.toLocaleString("vi-VN") },
              { title: t("dashboard.stats.col.fare", { fallback: "Cước ghi nhận" }), dataIndex: "fareVnd", align: "right", render: (value: number) => formatVnd(value) },
            ]}
          />
        </Panel>
      </div>

      <Panel
        title={t("dashboard.stats.pairs", { fallback: "Cặp ga đi - đến phổ biến" })}
        hint={t("dashboard.stats.pairsHint", { fallback: "Chuyến hoàn tất theo điểm lên và điểm xuống. Dùng để thấy nhu cầu đi lại giữa hai ga." })}
      >
        <Table
          size="small"
          rowKey={(row) => `${row.originName}→${row.destinationName}`}
          pagination={false}
          dataSource={data.topPairs}
          locale={{ emptyText: t("dashboard.stats.noData", { fallback: "Chưa có dữ liệu trong kỳ này" }) }}
          columns={[
            { title: t("dashboard.stats.col.origin", { fallback: "Điểm lên" }), dataIndex: "originName" },
            { title: t("dashboard.stats.col.destination", { fallback: "Điểm xuống" }), dataIndex: "destinationName" },
            { title: t("dashboard.stats.col.rides", { fallback: "Số chuyến" }), dataIndex: "rides", align: "right", render: (value: number) => value.toLocaleString("vi-VN") },
          ]}
        />
      </Panel>
    </div>
  )
}
