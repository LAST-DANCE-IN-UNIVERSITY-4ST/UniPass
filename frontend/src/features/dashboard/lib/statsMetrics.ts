import type { StaffAnalytics } from "../../../types/dashboard"

/** Passenger boardings in the period (accepted tap-in count from the server). */
export function passengerCount(data: StaffAnalytics): number {
  return data.totals.tapIn
}

/** Recorded journeys with data-quality problems that affect clearing follow-up. */
export function faultyJourneyCount(data: StaffAnalytics): number {
  return data.totals.ridesOverdue + data.totals.ridesInferred
}

/**
 * Top origin–destination pairs in the period; used as the intermodal demand indicator until a dedicated counter exists.
 */
export function intermodalPairRides(data: StaffAnalytics): number {
  return data.topPairs.reduce((sum, pair) => sum + pair.rides, 0)
}

export function intermodalPercent(data: StaffAnalytics): number | null {
  const total = data.totals.ridesCompleted
  if (total <= 0) return null
  const pairs = intermodalPairRides(data)
  return Math.round((pairs * 1000) / total) / 10
}