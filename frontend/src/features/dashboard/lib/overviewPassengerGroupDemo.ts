import type { StaffAnalytics } from "../../../types/dashboard"

/** Demo mix for the concession pie on staff overview (dev / explicit env). */
/** Demo mix: passenger categories only (no ticket / coverage types). */
const DEMO_WEIGHTS: { groupCode: string; groupName: string; weight: number }[] = [
  { groupCode: "REGULAR", groupName: "Khách thường", weight: 40 },
  { groupCode: "FREE_ELDERLY", groupName: "Người cao tuổi", weight: 18 },
  { groupCode: "FREE_POOR", groupName: "Hộ nghèo", weight: 14 },
  { groupCode: "PRIORITY_STUDENT", groupName: "Học sinh / sinh viên", weight: 12 },
  { groupCode: "FREE_DISABLED", groupName: "Người khuyết tật", weight: 8 },
  { groupCode: "FREE_MERIT", groupName: "Người có công", weight: 3 },
]

function isPassengerGroupDemoEnabled(): boolean {
  if (process.env.NEXT_PUBLIC_DASHBOARD_MOCK_PASSENGER_GROUPS === "false") return false
  if (process.env.NEXT_PUBLIC_DASHBOARD_MOCK_PASSENGER_GROUPS === "true") return true
  return process.env.NODE_ENV === "development"
}

/** Scale demo weights to `totalRides` (integer rides, sum equals total when total > 0). */
export function buildDemoPassengerGroups(totalRides: number): StaffAnalytics["byPassengerGroup"] {
  const total = totalRides > 0 ? totalRides : 96
  const weightSum = DEMO_WEIGHTS.reduce((s, row) => s + row.weight, 0)
  let allocated = 0
  const rows = DEMO_WEIGHTS.map((row, index) => {
    if (index === DEMO_WEIGHTS.length - 1) {
      return { groupCode: row.groupCode, groupName: row.groupName, rides: Math.max(0, total - allocated) }
    }
    const rides = Math.round((total * row.weight) / weightSum)
    allocated += rides
    return { groupCode: row.groupCode, groupName: row.groupName, rides }
  })
  return rows.filter((row) => row.rides > 0)
}

/** Replace API `byPassengerGroup` with a visible demo mix in local dev. */
export function applyPassengerGroupDemo(data: StaffAnalytics): StaffAnalytics {
  if (!isPassengerGroupDemoEnabled()) return data
  const completed = data.totals.ridesCompleted
  const fromMode = data.byMode.reduce((sum, row) => sum + row.rides, 0)
  const base = Math.max(completed, fromMode, 1)
  return { ...data, byPassengerGroup: buildDemoPassengerGroups(base) }
}