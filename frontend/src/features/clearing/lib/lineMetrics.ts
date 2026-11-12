import type { SettlementLine } from "../../../types/clearing"

// Kilometres of one settlement line in the API's own figures, or null when the API has none. The screen never invents a distance
// (UNI-84 SPECS B7, Q7). Display only, no money.
export function lineDistanceKm(
  line: Pick<SettlementLine, "biDistanceKm" | "totalDistanceM">,
): number | null {
  if (line.biDistanceKm !== undefined && line.biDistanceKm !== null) {
    return line.biDistanceKm
  }
  if (line.totalDistanceM !== undefined && line.totalDistanceM !== null) {
    return Math.round((line.totalDistanceM / 1000) * 10) / 10
  }
  return null
}

// The riders of a single-ride line as the API sent them: the listed names and how many riders are not listed. Null when the line
// carries no rider figure (a pass line, or a line the API could not match). Display only (UNI-84 SPECS B9, B10).
export type RiderSummary = { names: string[]; others: number }

export function riderSummary(
  line: Pick<SettlementLine, "passengerNames" | "passengerCount">,
): RiderSummary | null {
  if (line.passengerCount === undefined || line.passengerCount === null) {
    return null
  }
  const names = line.passengerNames ?? []
  return { names, others: Math.max(0, line.passengerCount - names.length) }
}

// Sum of the values the API gave; null when none was given, so a total never counts a missing figure as zero (UNI-84 SPECS B7).
export function sumKnown(values: ReadonlyArray<number | null>): number | null {
  const known = values.filter((value): value is number => value !== null)
  if (known.length === 0) {
    return null
  }
  return known.reduce((total, value) => total + value, 0)
}

// Same as sumKnown for kilometres, kept to one decimal like the column shows.
export function sumKnownKm(values: ReadonlyArray<number | null>): number | null {
  const total = sumKnown(values)
  return total === null ? null : Math.round(total * 10) / 10
}
