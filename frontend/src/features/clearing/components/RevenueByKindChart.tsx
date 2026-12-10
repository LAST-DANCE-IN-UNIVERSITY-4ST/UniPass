"use client"

import React, { useMemo } from "react"
import { Empty, Progress } from "antd"
import { Cell, Label, Pie, PieChart, ResponsiveContainer, Tooltip } from "recharts"
import type { OperatorStatementSummary } from "../../../types/clearing"
import { formatMoneyVnd } from "../lib/clearingFormat"
import { useTranslation } from "../../../lib/i18n/i18nContext"

export interface RevenueByKindChartProps {
  statement: OperatorStatementSummary
}

type KindSlice = {
  key: "singleRide" | "dayPass" | "weekPass" | "monthPass" | "free"
  name: string
  value: number
  color: string
}

// Share of a slice in percent with one decimal, for the legend only (the amounts themselves come from the API).
const shareOf = (value: number, total: number): string =>
  (total > 0 ? Math.round((value * 1000) / total) / 10 : 0).toLocaleString("vi-VN")

/**
 * Pie of the operator's revenue by ticket kind (single ride, day, week, month pass, free riders) with the total in the middle and a
 * legend of amounts and shares. Every amount comes from the statement the API returned; a kind with 0 is left out of the pie
 * (UNI-99-ui SPECS §1F.1).
 */
export function RevenueByKindChart({ statement }: RevenueByKindChartProps) {
  const { t } = useTranslation()

  const slices: KindSlice[] = useMemo(
    () =>
      [
        {
          key: "singleRide",
          value: statement.singleRideRevenueVnd ?? 0,
          color: "var(--color-chart-1)",
          name: t("clearing.colRevenueSingleRide", { fallback: "Doanh thu vé lượt" }),
        },
        {
          key: "dayPass",
          value: statement.dayPassRevenueVnd ?? 0,
          color: "var(--color-chart-2)",
          name: t("clearing.colRevenueDayPass", { fallback: "Doanh thu vé ngày" }),
        },
        {
          key: "weekPass",
          value: statement.weekPassRevenueVnd ?? 0,
          color: "var(--color-chart-3)",
          name: t("clearing.colRevenueWeekPass", { fallback: "Doanh thu vé tuần" }),
        },
        {
          key: "monthPass",
          value: statement.monthPassRevenueVnd ?? 0,
          color: "var(--color-chart-4)",
          name: t("clearing.colRevenueMonthPass", { fallback: "Doanh thu vé tháng" }),
        },
        {
          key: "free",
          value: statement.freeRevenueVnd ?? 0,
          color: "var(--color-chart-5)",
          name: t("clearing.colRevenueFree", { fallback: "Doanh thu vé miễn phí" }),
        },
      ] satisfies KindSlice[],
    [statement, t],
  )

  const visible = slices.filter((slice) => slice.value > 0)
  const total = statement.totalRevenueVnd ?? visible.reduce((acc, slice) => acc + slice.value, 0)
  const chartLabel = t("clearing.revenueByKindChartTitle", {
    fallback: "Tỷ trọng doanh thu theo loại vé",
  })

  if (visible.length === 0) {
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
    <div className="grid grid-cols-1 items-center gap-6 py-2 lg:grid-cols-[18rem_1fr] lg:gap-10">
      <div className="h-56 w-full" role="img" aria-label={chartLabel}>
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Pie
              data={visible}
              dataKey="value"
              nameKey="name"
              innerRadius="66%"
              outerRadius="96%"
              startAngle={90}
              endAngle={-270}
              stroke="var(--color-surface)"
              strokeWidth={2}
              cornerRadius={visible.length > 1 ? 3 : 0}
              isAnimationActive={false}
            >
              {visible.map((slice) => (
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

      <ul className="m-0 flex list-none flex-col gap-4 p-0">
        {slices.map((slice) => {
          const percent = total > 0 ? Math.round((slice.value * 1000) / total) / 10 : 0
          return (
            <li key={slice.key} className={slice.value > 0 ? "" : "opacity-60"}>
              <div className="mb-1 flex items-baseline gap-3 text-sm">
                <span
                  className="h-2.5 w-2.5 shrink-0 self-center rounded-full"
                  style={{ backgroundColor: slice.color }}
                  aria-hidden
                />
                <span className="min-w-0 flex-1 truncate text-text">{slice.name}</span>
                <span className="shrink-0 font-bold tabular-nums text-text">
                  {formatMoneyVnd(slice.value)}
                </span>
                <span className="w-14 shrink-0 text-right tabular-nums text-text-muted">
                  {shareOf(slice.value, total)}%
                </span>
              </div>
              <Progress
                percent={percent}
                showInfo={false}
                size={{ height: 8 }}
                strokeColor={slice.color}
                railColor="var(--color-surface-muted)"
                aria-label={slice.name}
              />
            </li>
          )
        })}
      </ul>
    </div>
  )
}
