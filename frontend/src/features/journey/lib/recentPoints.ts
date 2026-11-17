import type { PointValue } from "../types"

/**
 * The points a passenger chose lately, kept in the browser only (UNI-91 Q31): at most eight, newest first, never the device's
 * own position ("my location"), never sent to the server. Reading and writing are wrapped because storage can be missing or
 * blocked (private window, blocked site data).
 */

export const MAX_RECENT_POINTS = 8
const STORAGE_KEY = "unipass.journey.recentPoints"

export type RecentPoint = {
  /** `stop:<id>` or `at:<lat>,<lon>`; two entries with the same key are the same point. */
  key: string
  label: string
  point: { kind: "stop"; stopId: number } | { kind: "coords"; latitude: number; longitude: number }
}

/** The identity of a point, so choosing it again moves it up instead of listing it twice. */
export function keyOf(value: PointValue): string {
  return value.kind === "stop" ? `stop:${value.stopId}` : `at:${value.latitude.toFixed(5)},${value.longitude.toFixed(5)}`
}

/** The list with this point first. A point from the device is not kept. At most the limit stays; the older ones drop. */
export function addRecent(list: readonly RecentPoint[], value: PointValue, label: string, limit: number = MAX_RECENT_POINTS): RecentPoint[] {
  if (value.kind === "coords" && value.fromDevice) return [...list]
  const key = keyOf(value)
  const entry: RecentPoint =
    value.kind === "stop"
      ? { key, label, point: { kind: "stop", stopId: value.stopId } }
      : { key, label, point: { kind: "coords", latitude: value.latitude, longitude: value.longitude } }
  return [entry, ...list.filter((existing) => existing.key !== key)].slice(0, limit)
}

/** The stored text as a list; anything that is not a valid list or entry is dropped without an error. */
export function parseRecents(raw: string | null): RecentPoint[] {
  if (!raw) return []
  let parsed: unknown
  try {
    parsed = JSON.parse(raw)
  } catch {
    return []
  }
  if (!Array.isArray(parsed)) return []
  const kept: RecentPoint[] = []
  for (const item of parsed as unknown[]) {
    if (typeof item !== "object" || item === null) continue
    const { key, label, point } = item as { key?: unknown; label?: unknown; point?: unknown }
    if (typeof key !== "string" || typeof label !== "string" || typeof point !== "object" || point === null) continue
    const p = point as { kind?: unknown; stopId?: unknown; latitude?: unknown; longitude?: unknown }
    if (p.kind === "stop" && typeof p.stopId === "number") {
      kept.push({ key, label, point: { kind: "stop", stopId: p.stopId } })
    } else if (p.kind === "coords" && typeof p.latitude === "number" && typeof p.longitude === "number") {
      kept.push({ key, label, point: { kind: "coords", latitude: p.latitude, longitude: p.longitude } })
    }
  }
  return kept.slice(0, MAX_RECENT_POINTS)
}

/** The point to put back in a field when a recent entry is chosen. */
export function toPointValue(recent: RecentPoint): PointValue {
  return recent.point.kind === "stop"
    ? { kind: "stop", stopId: recent.point.stopId }
    : { kind: "coords", latitude: recent.point.latitude, longitude: recent.point.longitude, label: recent.label }
}

/** Reads the saved list; an empty list when storage is missing or blocked. */
export function loadRecents(): RecentPoint[] {
  try {
    return parseRecents(window.localStorage.getItem(STORAGE_KEY))
  } catch {
    return []
  }
}

/** Saves the list; does nothing when storage is missing or blocked. */
export function saveRecents(list: readonly RecentPoint[]): void {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(list))
  } catch {
    // Storage is a convenience only: without it the list simply is not kept.
  }
}

/** Forgets every recent point. */
export function clearRecents(): void {
  try {
    window.localStorage.removeItem(STORAGE_KEY)
  } catch {
    // See saveRecents.
  }
}
