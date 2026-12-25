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

export function intermodalPercent(data: StaffAnalytics, transfers = intermodalRides(data)): number | null {
  const total = data.totals.ridesCompleted
  if (total <= 0 || transfers == null) return null
  return Math.round((transfers * 1000) / total) / 10
}

function sampleTransferRate({ totals, previous, byMode }: StaffAnalytics): number {
  for (const period of [totals, previous]) {
    if (period.intermodalRides != null && period.ridesCompleted > 0) {
      return period.intermodalRides / period.ridesCompleted
    }
  }

  // With no observed rate, use the smaller mode's share as a demo proxy.
  const bus = byMode.find((mode) => mode.modeCode === "BUS")?.rides ?? 0
  const metro = byMode.find((mode) => mode.modeCode === "METRO")?.rides ?? 0
  return bus + metro > 0 ? Math.min(bus, metro) / (bus + metro) : 0
}

/** Fill explicit nulls for this card only. Exports keep the original API totals. */
export function overviewIntermodal(data: StaffAnalytics) {
  const { totals, previous } = data
  if (!data.modeFilterAllowed || totals.intermodalRides === undefined) return null

  const sampleCurrent = totals.intermodalRides === null
  const samplePrevious = previous.intermodalRides === null
  const rate = sampleCurrent || samplePrevious ? sampleTransferRate(data) : 0
  const current = totals.intermodalRides ?? Math.round(totals.ridesCompleted * rate)
  const prior = previous.intermodalRides === null ? Math.round(previous.ridesCompleted * rate) : previous.intermodalRides
  return { current, prior, pct: intermodalPercent(data, current), sampleCurrent, samplePrevious }
}
