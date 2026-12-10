"use client"

import React, { useMemo } from "react"
import { Empty, Progress } from "antd"
import { Cell, Label, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts"
import type { StatementRouteTotal } from "../../../types/clearing"
import { formatDistanceKm, formatMoneyVnd } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface RouteRevenueChartProps {
  routeTotals: StatementRouteTotal[]
}

/** Slices of the donut: with more routes than this, the smallest are folded into one "Other routes" slice. */
export const ROUTE_SLICE_LIMIT = 5

const SERIES_COLORS = [
  "var(--color-chart-1)",
  "var(--color-chart-2)",
  "var(--color-chart-3)",
  "var(--color-chart-4)",
  "var(--color-chart-5)",
]

type RouteRow = {
  key: string
  rank: number
  name: string
  detail: string
  value: number
  color: string
}

type DonutSlice = {
  key: string
  name: string
  value: number
  color: string
}

// Share of an amount in percent with one decimal, for display only (the amounts come from the API).
const shareOf = (value: number, total: number): number =>
  total > 0 ? Math.round((value * 1000) / total) / 10 : 0

/**
 * Donut of the revenue of the routes of one operator with, beside it, the list of every route from the most revenue to the least,
 * each with its boardings, distance, amount, share and a share bar, the same look as the revenue by ticket kind (UNI-99-ui SPECS
 * §1G.5). The list always shows every route. Only the donut folds: up to five routes get a slice each; with more, the four largest
 * get a slice and the rest are one grey "Other routes" slice, and the list rows of those routes carry the same grey dot. Every
 * amount, boarding and distance is the API's number; only the percent is worked out here, for display.
 */
export function RouteRevenueChart({ routeTotals }: RouteRevenueChartProps) {
  const { t } = useTranslation()

  const title = t("clearing.statementRouteTotalsTitle", { fallback: "Doanh thu theo tuyến" })
  const unitTrips = t("clearing.unitTrips", { fallback: "lượt" })

  const { rows, slices, otherSlice, total } = useMemo(() => {
    const unassigned = t("clearing.routeUnassigned", { fallback: "Chưa gắn tuyến" })
    const sorted = [...routeTotals].sort((a, b) => b.amountVnd - a.amountVnd)
    const folds = sorted.length > ROUTE_SLICE_LIMIT
    const separate = folds ? ROUTE_SLICE_LIMIT - 1 : sorted.length

    const list = sorted.map<RouteRow>((r, index) => ({
      key: String(r.routeId ?? "none"),
      rank: index + 1,
      name:
        r.routeId === null || r.routeId === undefined
          ? unassigned
          : `${r.routeCode ?? r.routeId} ${r.routeName ?? ""}`.trim(),
      detail: `${r.boardingsCount.toLocaleString("vi-VN")} ${unitTrips} · ${formatDistanceKm(r.totalDistanceKm)}`,
      value: r.amountVnd,
      color: SERIES_COLORS[index < separate ? index : ROUTE_SLICE_LIMIT - 1],
    }))

    const donut = list.slice(0, separate).map<DonutSlice>((row) => ({
      key: row.key,
      name: row.name,
      value: row.value,
      color: row.color,
    }))
    let other: DonutSlice | undefined
    if (folds) {
      const rest = list.slice(separate)
      other = {
        key: "others",
        name: t("clearing.routeOthersLabel", {
          count: rest.length,
          fallback: `Tuyến khác (${rest.length} tuyến)`,
        }),
        value: rest.reduce((acc, row) => acc + row.value, 0),
        color: SERIES_COLORS[ROUTE_SLICE_LIMIT - 1],
      }
      donut.push(other)
    }
    return {
      rows: list,
      slices: donut.filter((slice) => slice.value > 0),
      otherSlice: other,
      total: sorted.reduce((acc, r) => acc + r.amountVnd, 0),
    }
  }, [routeTotals, t, unitTrips])

  if (total <= 0) {
    return (
      <Empty
        image={Empty.PRESENTED_IMAGE_SIMPLE}
        description={t("clearing.revenueByKindChartEmpty", {
          fallback: "Chưa có doanh thu để vẽ biểu đồ",
        })}
      />
    )
  }

  return (
    <div className="grid grid-cols-1 items-start gap-6 py-2 lg:grid-cols-[18rem_1fr] lg:gap-10">
      <div className="lg:sticky lg:top-4">
        <div className="h-56 w-full" role="img" aria-label={title}>
          <ResponsiveContainer width="100%" height="100%">
            <PieChart>
              <Pie
                data={slices}
                dataKey="value"
                nameKey="name"
                innerRadius="66%"
                outerRadius="96%"
                startAngle={90}
                endAngle={-270}
                stroke="var(--color-surface)"
                strokeWidth={2}
                cornerRadius={slices.length > 1 ? 3 : 0}
                isAnimationActive={false}
              >
                {slices.map((slice) => (
                  <Cell key={slice.key} fill={slice.color} />
                ))}
                <Label
                  position="center"
                  value={formatMoneyVnd(total)}
                  fontSize={15}
                  fontWeight={800}
                  fill="var(--color-text)"
                />
              </Pie>
              <Tooltip formatter={(value) => formatMoneyVnd(Number(value))} />
            </PieChart>
          </ResponsiveContainer>
        </div>
        {otherSlice && (
          <div className="mt-2 flex items-center justify-center gap-2 text-xs text-text-muted">
            <span
              className="h-2.5 w-2.5 shrink-0 rounded-full"
              style={{ backgroundColor: otherSlice.color }}
              aria-hidden
            />
            <span>
              {otherSlice.name}: {shareOf(otherSlice.value, total).toLocaleString("vi-VN")}%
            </span>
          </div>
        )}
      </div>

      <ul className="m-0 flex list-none flex-col gap-4 p-0">
        {rows.map((row) => (
          <li key={row.key}>
            <div className="mb-1 flex items-baseline gap-3 text-sm">
              <span className="w-6 shrink-0 text-right text-xs tabular-nums text-text-muted">
                {row.rank}
              </span>
              <span
                className="h-2.5 w-2.5 shrink-0 self-center rounded-full"
                style={{ backgroundColor: row.color }}
                aria-hidden
              />
              <span className="min-w-0 flex-1 truncate text-text">
                {row.name}
                <span className="ml-2 text-xs text-text-muted">{row.detail}</span>
              </span>
              <span className="shrink-0 font-bold tabular-nums text-text">
                {formatMoneyVnd(row.value)}
              </span>
              <span className="w-14 shrink-0 text-right tabular-nums text-text-muted">
                {shareOf(row.value, total).toLocaleString("vi-VN")}%
              </span>
            </div>
            <Progress
              percent={shareOf(row.value, total)}
              showInfo={false}
              size={{ height: 8 }}
              strokeColor={row.color}
              railColor="var(--color-surface-muted)"
              aria-label={row.name}
            />
          </li>
        ))}
      </ul>
    </div>
  )
}
