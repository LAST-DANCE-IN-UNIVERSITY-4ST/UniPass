import dayjs from "dayjs"
import type { StaffAnalyticsQuery, StaffTapModeFilter } from "../../../services/dashboardService"
import type { JourneyStatus } from "../../../types/dashboard"

export type DashboardPreset = "today" | "last7" | "month" | "custom"

/** What the staff member chose; nothing is asked of the server until Apply (UNI-89 SPECS 4.11). */
export type DashboardFilter = {
  preset: DashboardPreset
  from: string
  to: string
  mode: StaffTapModeFilter
  /** Operator codes for the revenue view; tap analytics scope stays on the server. */
  operatorCodes: string[]
  routeIds: number[]
  stopId: number | null
  status: JourneyStatus | null
}

const DAY = "YYYY-MM-DD"

/** The days of a quick period, counted from `today` (yyyy-MM-dd, Vietnam). Both ends are included. */
export function dashboardPresetRange(preset: Exclude<DashboardPreset, "custom">, today: string): { from: string; to: string } {
  const now = dayjs(today)
  switch (preset) {
    case "today":
      return { from: now.format(DAY), to: now.format(DAY) }
    case "last7":
      return { from: now.subtract(6, "day").format(DAY), to: now.format(DAY) }
    case "month":
      return { from: now.startOf("month").format(DAY), to: now.format(DAY) }
  }
}

export function initialDashboardFilter(today: string, lockedMode: StaffTapModeFilter | null): DashboardFilter {
  return {
    preset: "last7",
    ...dashboardPresetRange("last7", today),
    mode: lockedMode ?? "ALL",
    operatorCodes: [],
    routeIds: [],
    stopId: null,
    status: null,
  }
}

/** True when the filter matches the initial 7-day default (nothing for Reset to clear). */
export function isDashboardFilterDefault(filter: DashboardFilter, today: string, lockedMode: StaffTapModeFilter | null): boolean {
  const baseline = initialDashboardFilter(today, lockedMode)
  return (
    filter.preset === baseline.preset &&
    filter.from === baseline.from &&
    filter.to === baseline.to &&
    filter.mode === baseline.mode &&
    filter.operatorCodes.length === 0 &&
    filter.routeIds.length === 0 &&
    filter.stopId == null &&
    filter.status == null
  )
}

/** The query the API reads. The status is not part of it: it belongs to the journey list only. */
/** Maps the UI mode to the API: BRT rides are stored as bus routes in P0 analytics. */
export function toAnalyticsQuery(filter: DashboardFilter): StaffAnalyticsQuery {
  const mode = filter.mode === "BRT" ? "BUS" : filter.mode
  return {
    from: filter.from,
    to: filter.to,
    mode,
    routeIds: filter.routeIds,
    stopId: filter.stopId ?? undefined,
  }
}

/** How many filters differ from the default, shown on the Apply button. The period always counts as chosen, so it is not counted. */
export function activeFilterCount(filter: DashboardFilter): number {
  return (
    (filter.mode !== "ALL" ? 1 : 0) +
    (filter.operatorCodes.length > 0 ? 1 : 0) +
    (filter.routeIds.length > 0 ? 1 : 0) +
    (filter.stopId != null ? 1 : 0) +
    (filter.status != null ? 1 : 0)
  )
}

/** Rides/fares filtered on the client when the staff chose BRT only. */
export function matchesBrtRoute(routeCode: string, routeKind: string): boolean {
  const text = `${routeCode} ${routeKind}`.toUpperCase()
  return text.includes("BRT")
}

/** Completed rides as a percent of the rides that can be judged, one decimal, or null when none can (UNI-89 SPECS 4.11). Display only. */
export function completionPercent(completed: number, eligible: number): number | null {
  if (eligible <= 0) return null
  return Math.round((completed * 1000) / eligible) / 10
}
