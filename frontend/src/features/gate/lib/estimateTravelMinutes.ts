/**
 * Rough on-screen travel time from API distance (display only; not fare math).
 * Bus/BRT ~18 km/h with stops; metro ~32 km/h.
 */
export function estimateTravelMinutes(distanceM: number, mode: "BUS" | "METRO" | "BRT" | string): number {
  if (!Number.isFinite(distanceM) || distanceM <= 0) return 0
  const km = distanceM / 1000
  const kmPerHour = mode === "METRO" ? 32 : 18
  return Math.max(1, Math.round((km / kmPerHour) * 60))
}
