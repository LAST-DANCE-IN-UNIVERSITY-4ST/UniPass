import type { GateDirection } from "../../../types/network"

const STORAGE_KEY = "unipass.gate.trip.byRoute.v2"
const LEGACY_KEY = "unipass.gate.trip.v1"

export type GateTripSession = {
  tripStep: 0 | 1
  boardStopId: number | null
  routeId: number
  stopId: number | null
  direction: GateDirection
}

type TripByRoute = Record<string, GateTripSession>

function readAll(): TripByRoute {
  if (typeof window === "undefined") return {}
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (raw) {
      const parsed = JSON.parse(raw) as TripByRoute
      return parsed && typeof parsed === "object" ? parsed : {}
    }
    // One-time migrate from single-trip v1
    const legacyRaw = window.localStorage.getItem(LEGACY_KEY)
    if (legacyRaw) {
      const legacy = JSON.parse(legacyRaw) as {
        tripStep?: 0 | 1
        boardStopId?: number | null
        routeId?: number | null
        stopId?: number | null
        direction?: GateDirection
      }
      if (legacy.routeId != null && legacy.tripStep === 1) {
        const migrated: TripByRoute = {
          [String(legacy.routeId)]: {
            tripStep: 1,
            boardStopId: legacy.boardStopId ?? null,
            routeId: legacy.routeId,
            stopId: legacy.stopId ?? null,
            direction: "ALIGHT",
          },
        }
        window.localStorage.setItem(STORAGE_KEY, JSON.stringify(migrated))
        window.localStorage.removeItem(LEGACY_KEY)
        return migrated
      }
      window.localStorage.removeItem(LEGACY_KEY)
    }
    return {}
  } catch {
    return {}
  }
}

function writeAll(map: TripByRoute): void {
  if (typeof window === "undefined") return
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(map))
}

/** Pending ALIGHT (tap-in done, tap-out not yet) for one route. */
export function loadGateTripForRoute(routeId: number): GateTripSession | null {
  const row = readAll()[String(routeId)]
  if (!row || row.tripStep !== 1) return null
  return row
}

/** Any unfinished trip — used after login to land on ALIGHT for that route. */
export function loadAnyPendingGateTrip(): GateTripSession | null {
  const all = readAll()
  const pending = Object.values(all).find((s) => s.tripStep === 1 && s.routeId != null)
  return pending ?? null
}

export function saveGateTripForRoute(session: GateTripSession): void {
  if (session.tripStep !== 1) {
    clearGateTripForRoute(session.routeId)
    return
  }
  const all = readAll()
  all[String(session.routeId)] = session
  writeAll(all)
}

export function clearGateTripForRoute(routeId: number): void {
  const all = readAll()
  delete all[String(routeId)]
  writeAll(all)
}

export function clearGateTripSession(): void {
  if (typeof window === "undefined") return
  window.localStorage.removeItem(STORAGE_KEY)
  window.localStorage.removeItem(LEGACY_KEY)
}

/** @deprecated use loadGateTripForRoute / loadAnyPendingGateTrip */
export function loadGateTripSession(): GateTripSession | null {
  return loadAnyPendingGateTrip()
}

/** @deprecated use saveGateTripForRoute */
export function saveGateTripSession(session: Omit<GateTripSession, "routeId"> & { routeId: number | null }): void {
  if (session.routeId == null) return
  saveGateTripForRoute({ ...session, routeId: session.routeId })
}
