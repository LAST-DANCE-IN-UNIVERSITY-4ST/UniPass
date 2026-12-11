import type { SettlementLine } from "../../../types/clearing";

// Kilometres of one settlement line in the API's own figures, or null when the API has none. The screen never invents a distance
// (UNI-84 SPECS B7, Q7). Display only, no money.
export function lineDistanceKm(
  line: Pick<SettlementLine, "biDistanceKm" | "totalDistanceM">,
): number | null {
  if (line.biDistanceKm !== undefined && line.biDistanceKm !== null) {
    return line.biDistanceKm;
  }
  if (line.totalDistanceM !== undefined && line.totalDistanceM !== null) {
    return Math.round((line.totalDistanceM / 1000) * 10) / 10;
  }
  return null;
}

// Metres of one settlement line: the API's exact figure, else its kilometres turned back into metres. Totals are summed in metres and turned
// into kilometres once, so a total never drifts by the rounding of its parts (UNI-99-ui §1J).
export function lineDistanceM(
  line: Pick<SettlementLine, "biDistanceKm" | "totalDistanceM">,
): number | null {
  if (line.totalDistanceM !== undefined && line.totalDistanceM !== null) {
    return line.totalDistanceM;
  }
  if (line.biDistanceKm !== undefined && line.biDistanceKm !== null) {
    return Math.round(line.biDistanceKm * 1000);
  }
  return null;
}

// Kilometres to one decimal of a metre total, null when there is no figure.
export function kmFromMetres(metres: number | null): number | null {
  return metres === null ? null : Math.round(metres / 100) / 10;
}

// The riders of a single-ride line as the API sent them: the listed names and how many riders are not listed. Null when the line
// carries no rider figure (a pass line, or a line the API could not match). Display only (UNI-84 SPECS B9, B10).
export type RiderSummary = { names: string[]; others: number };

export function riderSummary(
  line: Pick<SettlementLine, "passengerNames" | "passengerCount">,
): RiderSummary | null {
  if (line.passengerCount === undefined || line.passengerCount === null) {
    return null;
  }
  const names = line.passengerNames ?? [];
  return { names, others: Math.max(0, line.passengerCount - names.length) };
}

// The riders of a whole ticket row: the distinct listed names of its lines and the sum of the riders they do not list. Null when no
// line carries a rider figure. Display only, so the owner shows once on the ticket row and not again on every route line.
export function mergeRiders(
  riders: ReadonlyArray<RiderSummary | null>,
): RiderSummary | null {
  const known = riders.filter((r): r is RiderSummary => r !== null);
  if (known.length === 0) {
    return null;
  }
  const names = Array.from(new Set(known.flatMap((r) => r.names)));
  return { names, others: known.reduce((total, r) => total + r.others, 0) };
}

// Sum of the values the API gave; null when none was given, so a total never counts a missing figure as zero (UNI-84 SPECS B7).
export function sumKnown(values: ReadonlyArray<number | null>): number | null {
  const known = values.filter((value): value is number => value !== null);
  if (known.length === 0) {
    return null;
  }
  return known.reduce((total, value) => total + value, 0);
}

// Same as sumKnown for kilometres, kept to one decimal like the column shows.
export function sumKnownKm(
  values: ReadonlyArray<number | null>,
): number | null {
  const total = sumKnown(values);
  return total === null ? null : Math.round(total * 10) / 10;
}
