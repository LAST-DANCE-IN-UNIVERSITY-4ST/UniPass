import { apiRequest } from "../lib/api/apiClient"
import type { StaffTapDashboard } from "../types/dashboard"

export function getStaffTapStats(days = 14): Promise<StaffTapDashboard> {
  return apiRequest<StaffTapDashboard>(`/dashboard/tap-stats?days=${days}`)
}
