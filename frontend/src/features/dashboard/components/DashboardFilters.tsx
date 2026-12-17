"use client"

import { useEffect, useMemo, useState } from "react"
import { Badge, Button, DatePicker, Segmented, Select } from "antd"
import dayjs, { type Dayjs } from "dayjs"
import { useTranslation } from "../../../lib/i18n/i18nContext"
import { fetchRouteStopSequence, listRoutes } from "../../../services/networkCatalogService"
import type { RouteDto } from "../../../types/network"
import type { RouteStopOnRouteDto } from "../../../types/routeDiagram"
import { activeFilterCount, dashboardPresetRange, type DashboardFilter, type DashboardPreset } from "../lib/dashboardFilter"

const DAY = "YYYY-MM-DD"
const PRESETS: Array<Exclude<DashboardPreset, "custom">> = ["today", "last7", "month"]
const PRESET_FALLBACK: Record<Exclude<DashboardPreset, "custom">, string> = { today: "Hôm nay", last7: "7 ngày", month: "Tháng này" }

const OPERATOR_OPTIONS = [
  { value: "TRANSERCO", label: "TRANSERCO" },
  { value: "METRO", label: "Metro HN" },
  { value: "BRT", label: "BRT" },
] as const

type Props = {
  value: DashboardFilter
  onChange: (next: DashboardFilter) => void
  onApply: () => void
  onReset: () => void
  /** True for Fare Management Center staff, who may choose the mode and operator; operator staff are locked to their own. */
  modeFilterAllowed: boolean
  operatorFilterAllowed: boolean
  /** BUS or METRO when the staff member is locked to one mode, otherwise null. */
  lockedMode: "BUS" | "METRO" | null
  /** Today in Vietnam, yyyy-MM-dd. */
  today: string
  /** True when the draft differs from what the screen shows now. */
  dirty: boolean
  /** When true, filter is already the default 7-day baseline with nothing applied to clear. */
  resetDisabled?: boolean
}

/**
 * The filters of the staff dashboard: a quick period, a day range, the mode (Fare Management Center only), routes, one stop of
 * a single chosen route, and Apply and Reset. Nothing reaches the server until Apply (UNI-89 SPECS 4.11). Routes follow the mode;
 * stops follow the route.
 */
export function DashboardFilters({ value, onChange, onApply, onReset, modeFilterAllowed, operatorFilterAllowed, lockedMode, today, dirty, resetDisabled = false }: Props) {
  const { t } = useTranslation()
  const [routes, setRoutes] = useState<RouteDto[]>([])
  const [stops, setStops] = useState<RouteStopOnRouteDto[]>([])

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

  // The stops are those of the route, so the stop filter needs exactly one route.
  const singleRoute = value.routeIds.length === 1 ? value.routeIds[0] : null
  useEffect(() => {
    if (singleRoute == null) {
      setStops([])
      return
    }
    let cancelled = false
    fetchRouteStopSequence(singleRoute)
      .then((sequence) => {
        if (!cancelled) setStops(sequence.stops)
      })
      .catch(() => {
        if (!cancelled) setStops([])
      })
    return () => {
      cancelled = true
    }
  }, [singleRoute])

  const mode = lockedMode ?? value.mode
  const routeOptions = useMemo(
    () =>
      routes
        .filter((route) => mode === "ALL" || (mode === "METRO") === (route.modeId === 2))
        .map((route) => ({ value: route.routeId, label: `${route.routeCode} · ${route.routeName}` })),
    [routes, mode],
  )
  const count = activeFilterCount(value)

  return (
    <div className="flex flex-col gap-3 rounded-lg border border-border bg-surface p-3 sm:p-4">
      <div className="flex flex-wrap items-center gap-2">
        {PRESETS.map((preset) => (
          <Button
            key={preset}
            size="small"
            type={value.preset === preset ? "primary" : "default"}
            onClick={() => onChange({ ...value, preset, ...dashboardPresetRange(preset, today) })}
          >
            {t(`dashboard.stats.preset.${preset}`, { fallback: PRESET_FALLBACK[preset] })}
          </Button>
        ))}
        <DatePicker.RangePicker
          size="small"
          allowClear={false}
          format="DD/MM/YYYY"
          value={[dayjs(value.from, DAY), dayjs(value.to, DAY)] as [Dayjs, Dayjs]}
          disabledDate={(day) => day.isAfter(dayjs(today, DAY), "day")}
          onChange={(days) => {
            if (days?.[0] && days[1]) onChange({ ...value, preset: "custom", from: days[0].format(DAY), to: days[1].format(DAY) })
          }}
        />
        <span className="text-xs text-text-muted">{t("dashboard.stats.timezone", { fallback: "Múi giờ Asia/Ho_Chi_Minh" })}</span>
      </div>

      <div className="flex flex-col gap-2 lg:flex-row lg:flex-wrap lg:items-center">
        {modeFilterAllowed && lockedMode === null ? (
          <Segmented
            value={value.mode}
            onChange={(next) => onChange({ ...value, mode: next as DashboardFilter["mode"], routeIds: [], stopId: null })}
            options={[
              { value: "ALL", label: t("dashboard.stats.mode.ALL", { fallback: "Tất cả" }) },
              { value: "BUS", label: t("dashboard.stats.mode.BUS", { fallback: "Bus" }) },
              { value: "BRT", label: t("dashboard.stats.mode.BRT", { fallback: "BRT" }) },
              { value: "METRO", label: t("dashboard.stats.mode.METRO", { fallback: "Metro" }) },
            ]}
          />
        ) : null}
        {operatorFilterAllowed ? (
          <Select
            mode="multiple"
            allowClear
            maxTagCount="responsive"
            value={value.operatorCodes}
            placeholder={t("dashboard.stats.operators", { fallback: "Đơn vị vận hành (chọn nhiều)" })}
            options={OPERATOR_OPTIONS.map((item) => ({ value: item.value, label: item.label }))}
            onChange={(operatorCodes: string[]) => onChange({ ...value, operatorCodes })}
            className="w-full lg:w-64"
          />
        ) : null}
        <Select
          mode="multiple"
          allowClear
          maxTagCount="responsive"
          showSearch={{ optionFilterProp: "label" }}
          value={value.routeIds}
          placeholder={t("dashboard.stats.routes", { fallback: "Tuyến (chọn nhiều)" })}
          options={routeOptions}
          onChange={(routeIds: number[]) => onChange({ ...value, routeIds, stopId: null })}
          className="w-full lg:w-72"
        />
        <Select
          allowClear
          showSearch={{ optionFilterProp: "label" }}
          disabled={singleRoute == null}
          value={value.stopId ?? undefined}
          placeholder={
            singleRoute == null
              ? t("dashboard.stats.stopNeedRoute", { fallback: "Chọn đúng một tuyến để lọc theo ga" })
              : t("dashboard.stats.stop", { fallback: "Ga / điểm dừng" })
          }
          options={stops.map((stop) => ({ value: stop.stopId, label: `${stop.stopCode} · ${stop.stopName}` }))}
          onChange={(stopId: number | undefined) => onChange({ ...value, stopId: stopId ?? null })}
          className="w-full lg:w-64"
        />
        <div className="flex items-center gap-2 lg:ml-auto">
          <Button disabled={resetDisabled} onClick={onReset}>
            {t("dashboard.stats.reset", { fallback: "Xóa lọc" })}
          </Button>
          <Badge count={count} size="small" offset={[-4, 2]}>
            <Button type="primary" onClick={onApply} disabled={!dirty}>
              {t("dashboard.stats.apply", { fallback: "Áp dụng" })}
            </Button>
          </Badge>
        </div>
      </div>
    </div>
  )
}
