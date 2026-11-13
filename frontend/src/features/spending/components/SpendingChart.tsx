"use client"

import dayjs from "dayjs"
import { Bar, BarChart, CartesianGrid, Legend, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { formatVnd } from "../../wallet/lib/ledgerLabel"
import type { SpendingBucket, SpendingSummary } from "../../../types/spending"

// Every day (or month) of the period gets a column, also the ones without a line, so the axis has no gaps.
function fillBuckets(summary: SpendingSummary): SpendingBucket[] {
  const byStart = new Map(summary.series.map((bucket) => [bucket.bucketStart, bucket]))
  const unit = summary.granularity === "MONTH" ? "month" : "day"
  const filled: SpendingBucket[] = []
  let cursor = dayjs(summary.from)
  if (unit === "month") cursor = cursor.startOf("month")
  const end = dayjs(summary.to)
  while (!cursor.isAfter(end)) {
    const key = cursor.format("YYYY-MM-DD")
    filled.push(byStart.get(key) ?? { bucketStart: key, busVnd: 0, metroVnd: 0, ticketVnd: 0 })
    cursor = cursor.add(1, unit)
  }
  return filled
}

/** Stacked columns of bus, metro and ticket spending per day or per month (UNI-89 4.8). */
export function SpendingChart({ summary }: { summary: SpendingSummary }) {
  const { t } = useTranslation()
  const data = fillBuckets(summary).map((bucket) => ({
    ...bucket,
    label: dayjs(bucket.bucketStart).format(summary.granularity === "MONTH" ? "MM/YYYY" : "DD/MM"),
  }))
  if (summary.totals.totalVnd === 0) {
    return (
      <p className="m-0 p-4 text-sm text-text-muted sm:p-5">
        {t("spending.chartEmpty", { fallback: "Chưa có khoản chi nào trong kỳ này." })}
      </p>
    )
  }
  return (
    <div className="h-64 w-full p-2 sm:p-4" role="img" aria-label={t("spending.chartAria", { fallback: "Biểu đồ chi tiêu theo thời gian" })}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data}>
          <CartesianGrid strokeDasharray="3 3" vertical={false} />
          <XAxis dataKey="label" tick={{ fontSize: 11 }} interval="preserveStartEnd" />
          <YAxis tick={{ fontSize: 11 }} width={64} tickFormatter={(value: number) => value.toLocaleString("vi-VN")} />
          <Tooltip formatter={(value) => formatVnd(Number(value))} />
          <Legend />
          <Bar dataKey="busVnd" stackId="spend" name={t("spending.kpi.bus", { fallback: "Chi đi bus" })} fill="var(--color-bus)" />
          <Bar dataKey="metroVnd" stackId="spend" name={t("spending.kpi.metro", { fallback: "Chi đi metro" })} fill="var(--color-metro)" />
          <Bar dataKey="ticketVnd" stackId="spend" name={t("spending.kpi.ticket", { fallback: "Mua vé" })} fill="var(--color-info)" />
        </BarChart>
      </ResponsiveContainer>
    </div>
  )
}
