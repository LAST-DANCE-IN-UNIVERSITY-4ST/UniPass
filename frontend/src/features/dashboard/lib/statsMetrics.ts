import type { StaffAnalytics } from "../../../types/dashboard"

/** Passenger boardings in the period (accepted tap-in count from the server). */
export function passengerCount(data: StaffAnalytics): number {
  return data.totals.tapIn
}

/** Recorded journeys with data-quality problems that affect clearing follow-up. */
export function faultyJourneyCount(data: StaffAnalytics): number {
  return data.totals.ridesOverdue + data.totals.ridesInferred
}

/** Transfers require access to both modes. A server predating this field cannot report them either. */
export function intermodalRides(data: StaffAnalytics): number | null {
  return data.modeFilterAllowed ? data.totals.intermodalRides ?? null : null
}

export function intermodalPercent(data: StaffAnalytics): number | null {
  const total = data.totals.ridesCompleted
  const transfers = intermodalRides(data)
  if (total <= 0 || transfers == null) return null
  return Math.round((transfers * 1000) / total) / 10
}
