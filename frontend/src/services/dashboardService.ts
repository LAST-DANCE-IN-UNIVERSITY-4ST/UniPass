import { apiRequest } from "../lib/api/apiClient"
import type { StaffTapDashboard } from "../types/dashboard"

export type StaffTapStatsQuery = {
  from: string
  to: string
}

export function getStaffTapStats(query: StaffTapStatsQuery): Promise<StaffTapDashboard> {
  const params = new URLSearchParams({ from: query.from, to: query.to })
  return apiRequest<StaffTapDashboard>(`/dashboard/tap-stats?${params.toString()}`)
}
