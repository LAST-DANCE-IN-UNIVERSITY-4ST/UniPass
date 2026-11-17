import type { Journey } from "../types"

/** Metres as kilometres with one decimal for display, for example 5300 gives "5,3" in Vietnamese. Display only, no money. */
export function formatKm(metres: number, locale: string): string {
  return (metres / 1000).toLocaleString(locale === "vi" ? "vi-VN" : "en-US", {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1,
  })
}

/** One chip of the route chain on a result card: a walk, or a bus or metro ride with its route code. */
export type ChainItem = { kind: "walk" } | { kind: "bus" | "metro"; code: string }

/** The legs of a journey as chips in order, leaving out walks of 0 m (a start or end that already is a stop). */
export function chainOf(journey: Journey): ChainItem[] {
  const items: ChainItem[] = []
  for (const leg of journey.legs) {
    if (leg.mode === "WALK") {
      if (leg.distanceM > 0) items.push({ kind: "walk" })
    } else {
      items.push({ kind: leg.mode === "METRO" ? "metro" : "bus", code: leg.routeCode ?? "" })
    }
  }
  return items
}

/** Number of vehicle rides in a journey. */
export function rideCount(journey: Journey): number {
  return journey.legs.filter((leg) => leg.mode !== "WALK").length
}
