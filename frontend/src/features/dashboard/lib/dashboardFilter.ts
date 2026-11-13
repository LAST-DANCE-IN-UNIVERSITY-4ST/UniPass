import dayjs from "dayjs"
import type { StaffAnalyticsQuery, StaffTapModeFilter } from "../../../services/dashboardService"
import type { JourneyStatus } from "../../../types/dashboard"

export type DashboardPreset = "today" | "yesterday" | "last7" | "last30" | "custom"

/** What the staff member chose; nothing is asked of the server until Apply (UNI-89 SPECS 4.11). */
export type DashboardFilter = {
  preset: DashboardPreset
  from: string
  to: string
  mode: StaffTapModeFilter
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
    case "yesterday": {
      const yesterday = now.subtract(1, "day").format(DAY)
      return { from: yesterday, to: yesterday }
    }
    case "last7":
      return { from: now.subtract(6, "day").format(DAY), to: now.format(DAY) }
    case "last30":
      return { from: now.subtract(29, "day").format(DAY), to: now.format(DAY) }
  }
}

export function initialDashboardFilter(today: string, lockedMode: StaffTapModeFilter | null): DashboardFilter {
  return { preset: "last7", ...dashboardPresetRange("last7", today), mode: lockedMode ?? "ALL", routeIds: [], stopId: null, status: null }
}

/** The query the API reads. The status is not part of it: it belongs to the journey list only. */
export function toAnalyticsQuery(filter: DashboardFilter): StaffAnalyticsQuery {
  return {
    from: filter.from,
    to: filter.to,
    mode: filter.mode,
    routeIds: filter.routeIds,
    stopId: filter.stopId ?? undefined,
  }
}

/** How many filters differ from the default, shown on the Apply button. The period always counts as chosen, so it is not counted. */
export function activeFilterCount(filter: DashboardFilter): number {
  return (filter.mode !== "ALL" ? 1 : 0) + (filter.routeIds.length > 0 ? 1 : 0) + (filter.stopId != null ? 1 : 0) + (filter.status != null ? 1 : 0)
}

/** Completed rides as a percent of the rides that can be judged, one decimal, or null when none can (UNI-89 SPECS 4.11). Display only. */
export function completionPercent(completed: number, eligible: number): number | null {
  if (eligible <= 0) return null
  return Math.round((completed * 1000) / eligible) / 10
}
