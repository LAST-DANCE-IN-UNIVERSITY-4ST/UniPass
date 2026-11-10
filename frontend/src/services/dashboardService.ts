import { apiRequest } from "../lib/api/apiClient"
import type { StaffTapDashboard } from "../types/dashboard"

export type StaffTapModeFilter = "ALL" | "BUS" | "METRO"

export type StaffTapStatsQuery = {
  from: string
  to: string
  /** ALL = bus + metro (default); BUS; METRO. */
  mode?: StaffTapModeFilter
}

export function getStaffTapStats(query: StaffTapStatsQuery): Promise<StaffTapDashboard> {
  const params = new URLSearchParams({ from: query.from, to: query.to })
  if (query.mode) params.set("mode", query.mode)
  return apiRequest<StaffTapDashboard>(`/dashboard/tap-stats?${params.toString()}`)
}
