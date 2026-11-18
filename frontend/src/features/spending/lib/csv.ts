import type { RideHistory } from "../../../types/ride"

// A cell with a comma, a quote or a line break is wrapped in quotes and its quotes are doubled (RFC 4180).
function cell(value: string | number | null): string {
  // A text cell that starts with = + - or @ would run as a formula in a spreadsheet: a leading quote keeps it text.
  const text = value == null ? "" : typeof value === "string" && /^[=+\-@]/.test(value) ? `'${value}` : String(value)
  return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
}

/**
 * The rides of the statistics screen as CSV text: a header row, then one row per ride. Amounts stay the integer VND the
 * API returned and distances the integer metres (UNI-89 Q16). No library.
 */
export function buildSpendingCsv(rides: readonly RideHistory[], headers: readonly string[]): string {
  const rows = rides.map((ride) =>
    [
      ride.rideId,
      ride.boardedAt,
      ride.alightedAt,
      ride.mode,
      ride.routeCode,
      ride.originStopName,
      ride.destinationStopName,
      ride.distanceM,
      ride.fareAmountVnd,
      ride.coverageType,
      ride.status,
    ]
      .map(cell)
      .join(","),
  )
  return [headers.map(cell).join(","), ...rows].join("\r\n")
}
