"use client"

import { useEffect, useState } from "react"
import { Button, DatePicker, Segmented, Select } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { listRoutes } from "../../../services/networkCatalogService"
import type { RouteDto } from "../../../types/network"
import { vietnamDay } from "../../wallet/lib/ledgerPresentation"
import { isWithinSpendingLimit, MAX_SPENDING_DAYS, spendingMonthRange, spendingRangePreset, type SpendingPreset, type SpendingRange } from "../lib/spendingRange"

export type SpendingFilterState = {
  range: SpendingRange
  /** The quick button that produced the range, or null when the days were picked by hand. */
  preset: SpendingPreset | null
  mode: "ALL" | "BUS" | "METRO"
  routeId: number | null
}

export function initialSpendingFilter(today: string = vietnamDay(new Date())): SpendingFilterState {
  return { range: spendingRangePreset("thisMonth", today), preset: "thisMonth", mode: "ALL", routeId: null }
}

const DAY = "YYYY-MM-DD"
const PRESETS: SpendingPreset[] = ["today", "last7", "thisMonth", "lastMonth"]
const PRESET_FALLBACK: Record<SpendingPreset, string> = {
  today: "Hôm nay",
  last7: "7 ngày",
  thisMonth: "Tháng này",
  lastMonth: "Tháng trước",
}

/** Quick periods, a month picker, a day range, bus or metro, and one route (UNI-89 4.8). */
export function SpendingFilters({ value, onChange }: { value: SpendingFilterState; onChange: (next: SpendingFilterState) => void }) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<RouteDto[]>([])
  useEffect(() => {
    let cancelled = false
    listRoutes()
      .then((list) => {
        if (!cancelled) setRoutes(list)
      })
      .catch(() => {
        if (!cancelled) setRoutes([])
      })
    return () => {
      cancelled = true
    }
  }, [])

  const dayRange: [Dayjs, Dayjs] = [dayjs(value.range.from, DAY), dayjs(value.range.to, DAY)]
  const routeOptions = routes
    .filter((route) => value.mode === "ALL" || (value.mode === "METRO") === (route.modeId === 2))
    .map((route) => ({ value: route.routeId, label: `${route.routeCode} · ${route.routeName}` }))

  return (
    <div className="flex flex-col gap-3 px-4 py-3 sm:px-5" style={{ borderBottom: "1px solid var(--color-border)" }}>
      <div className="flex flex-wrap items-center gap-2">
        {PRESETS.map((preset) => (
          <Button
            key={preset}
            size="small"
            type={value.preset === preset ? "primary" : "default"}
            onClick={() => onChange({ ...value, preset, range: spendingRangePreset(preset, vietnamDay(new Date())) })}
          >
            {t(`spending.preset.${preset}`, { fallback: PRESET_FALLBACK[preset] })}
          </Button>
        ))}
        <DatePicker
          picker="month"
          size="small"
          allowClear={false}
          placeholder={t("spending.pickMonth", { fallback: "Chọn tháng" })}
          value={value.preset === null && value.range.from.endsWith("-01") ? dayjs(value.range.from, DAY) : null}
          onChange={(month) => {
            if (month) onChange({ ...value, preset: null, range: spendingMonthRange(month.format("YYYY-MM")) })
          }}
        />
      </div>
      <div className="flex flex-col gap-2 sm:flex-row sm:flex-wrap sm:items-center">
        <DatePicker.RangePicker
          allowClear={false}
          value={dayRange}
          format="DD/MM/YYYY"
          // Days more than 366 away from the first day picked cannot be chosen: the statistics API refuses a longer period.
          disabledDate={(day, info) => {
            const start = (info as { from?: Dayjs }).from
            return start != null && Math.abs(day.diff(start, "day")) + 1 > MAX_SPENDING_DAYS
          }}
          onChange={(days) => {
            if (days?.[0] && days[1] && isWithinSpendingLimit(days[0].format(DAY), days[1].format(DAY))) {
              onChange({ ...value, preset: null, range: { from: days[0].format(DAY), to: days[1].format(DAY) } })
            }
          }}
          className="w-full sm:w-auto"
        />
        <Segmented
          value={value.mode}
          options={[
            { value: "ALL", label: t("spending.mode.ALL", { fallback: "Tất cả" }) },
            { value: "BUS", label: t("spending.mode.BUS", { fallback: "Bus" }) },
            { value: "METRO", label: t("spending.mode.METRO", { fallback: "Metro" }) },
          ]}
          onChange={(mode) => onChange({ ...value, mode: mode as SpendingFilterState["mode"], routeId: null })}
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: "label" }}
          value={value.routeId ?? undefined}
          placeholder={t("spending.route", { fallback: "Tuyến" })}
          options={routeOptions}
          onChange={(routeId) => onChange({ ...value, routeId: routeId ?? null })}
          className="w-full sm:w-64"
        />
      </div>
    </div>
  )
}
